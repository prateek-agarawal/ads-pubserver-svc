package com.abm.pubserver.resources;

import com.abm.auction.bid.cache.BidCache;
import com.abm.auction.bid.cache.BidCacheV2;
import com.abm.auction.bid.model.Bid;
import com.abm.auction.bid.model.BidCacheKey;
import com.abm.pubserver.cache.CacheFacade;
import com.abm.pubserver.config.AdsPubServerConfig;
import com.abm.pubserver.config.BidMetaStorage;
import com.abm.pubserver.config.DefaultHttpConfig;
import com.abm.pubserver.meters.CacheableMetrics;
import com.abm.ssp.common.data.bigtable.BidMeta;
import com.abm.ssp.common.data.bigtable.repository.BidRepository;
import com.abm.ssp.common.data.spanner.repository.SpannerRepository;
import com.fasterxml.jackson.core.io.CharTypes;
import com.king.pflight.config.StaticConfig;
import com.king.pflight.core.util.TimeProvider;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.RandomStringUtils;
import org.apache.commons.lang3.StringUtils;

import javax.inject.Inject;
import javax.ws.rs.GET;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.QueryParam;
import javax.ws.rs.core.MediaType;
import javax.xml.bind.annotation.XmlAccessType;
import javax.xml.bind.annotation.XmlAccessorType;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CompletableFuture;

import static com.abm.pubserver.constants.Constants.*;

/**
 * This class provides an API endpoint to fetch VAST XML a given adTagUrid.
 * Vast returned by this API are for GAM Player (GMA-indirect).
 * URL format: https://ams.king.com/pserver/v1/vast?adtagurid=${ADTAGURID}_${INDEX}
 */
@Slf4j
@Path("/v1/vast")
@Produces(MediaType.APPLICATION_XML)
@XmlAccessorType(XmlAccessType.FIELD)
public class VastResource {

    private BidCache bidCache;
    private BidCacheV2 bidCacheV2;
    private CacheFacade cacheFacade;
    private TimeProvider timeProvider;
    private DefaultHttpConfig httpConfig;
    private AdsPubServerConfig adsPubServerConfig;
    private final CacheableMetrics metrics;
    private final BidRepository bidRepository;
    private final SpannerRepository spannerRepository;

    @Inject
    public VastResource(BidCache bidCache,
                        BidCacheV2 bidCacheV2,
                        CacheFacade cacheFacade,
                        CacheableMetrics metrics,
                        TimeProvider timeProvider,
                        BidRepository bidRepository,
                        SpannerRepository spannerRepository,
                        StaticConfig staticConfig) {
        this.metrics = metrics;
        this.bidCache = bidCache;
        this.bidCacheV2 = bidCacheV2;
        this.cacheFacade = cacheFacade;
        this.timeProvider = timeProvider;
        this.bidRepository = bidRepository;
        this.spannerRepository = spannerRepository;
        this.adsPubServerConfig = staticConfig.get("adspubserver", AdsPubServerConfig.class);
        this.httpConfig = staticConfig.get("httpconfig.amazon", DefaultHttpConfig.class);
        httpConfig.setName("amazon");
    }

    @GET
    @Produces(MediaType.APPLICATION_XML)
    public CompletableFuture<String> getVast(@QueryParam("adtagurid") String vastAdTagUrid) {

        metrics.apiRequestCount(VAST_API_METER_NAME, null, null).incr();

        long vastCallStart = timeProvider.getCurrentTimeNanos();

        BidCacheKey bidCacheKey;

        if (vastAdTagUrid.contains("_")) {

            String[] parts = vastAdTagUrid.split("_");
            bidCacheKey = new BidCacheKey(parts[0]);
            Integer index = Integer.valueOf(parts[1]);

            //get bid from new bidCache with index
            return getVastForBidWithIndex(bidCacheKey, index, vastCallStart);
        } else {
            bidCacheKey = new BidCacheKey(vastAdTagUrid);
            return getVast(bidCacheKey, vastCallStart);
        }
    }

    private CompletableFuture<String> getVast(BidCacheKey bidCacheKey, long vastCallStart) {
        CompletableFuture<Bid> cachedBid = bidCache.getBid(bidCacheKey);
        return cachedBid.thenComposeAsync(bid -> {
            String defaultXml = constructEmptyVast();
            if (bid == null || System.currentTimeMillis() > bid.getExpireTimestamp()) {
                metrics.vastFailedResponseCount(-1, -1, NO_BID_FOUND).incr();
                return CompletableFuture.completedFuture(defaultXml);
            }
            log.debug("For adTagUrid {}, received bid {}, ", bidCacheKey.getKey(), bid);

            Integer publisherAppId = bid.getPublisherAppId();
            long abmUserId = bid.getAbmUserId();
            Integer networkId = bid.getNetworkId();

            metrics.vastRequestCount(networkId, publisherAppId).incr();

            String adm = null;
            if (bid.getExtKeyValues().get(ADM) != null) {
                adm = bid.getExtKeyValues().get(ADM).getValue();
                log.debug("For abmUserId={}, adTagUrid={}, networkId={}, received adm={}, ", abmUserId, bidCacheKey.getKey(), networkId, adm);
            }

            return loadAdm(bidCacheKey.getKey(), bid).thenApplyAsync(loadedAdm -> {
                String vast = constructEmptyVast();
                if (StringUtils.isEmpty(loadedAdm)) {
                    log.warn("No ADM due to developer error");
                    metrics.vastFailedResponseCount(networkId, publisherAppId, NO_ADM_FOUND).incr();
                } else {
                    ByteBuffer vastByteBuffer = ByteBuffer.wrap(loadedAdm.getBytes(StandardCharsets.UTF_8));
                    vast = decodeBuffer(vastByteBuffer);
                    if (isAmazonNetwork(networkId)) {
                        String cacheBuster = "&rnd=" + RandomStringUtils.randomNumeric(8);
                        // Add cacheBuster to the URL
                        vast += cacheBuster;
                    } else {
                        vast = vast.replace(AUCTION_PRICE_MACRO, bid.getPrice().toString());
                    }
                    metrics.vastSuccessResponseCount(networkId, publisherAppId).incr();
                    bid.setLoaded(true);
                    if (bid.getExpireTimestamp() - System.currentTimeMillis() < 5000) {
                        bid.setExpireTimestamp(System.currentTimeMillis() + 5000);
                    }
                    bidCache.setBid(bidCacheKey, bid);
                }
                long vastCallEnd = (timeProvider.getCurrentTimeNanos() - vastCallStart) / 1000000; // convert nanos to millisecond
                metrics.vastCallProcessingTime().sample(vastCallEnd);
                if (vastCallEnd > adsPubServerConfig.getVastProcessingOutlierTimeout()) {
                    metrics.vastProcessingTimeoutOutliers(networkId, publisherAppId, INTERNAL_TIMEOUT_ERROR).incr();
                }
                log.debug("For abmUserId={},Response VAST xml returned : {} ", abmUserId, vast);
                return vast;
            });
        }).exceptionally(ex -> {
            metrics.vastFailedResponseCount(-2, -2, INTERNAL_RUNTIME_ERROR_OTHER).incr();
            return constructEmptyVast();
        });
    }

    private CompletableFuture<String> getVastForBidWithIndex(BidCacheKey bidCacheKey, Integer index, long vastCallStart) {
        CompletableFuture<Bid> cachedBid = bidCacheV2.getBid(bidCacheKey, index);

        return cachedBid.thenComposeAsync(bid -> {
            String defaultXml = constructEmptyVast();
            if (bid == null || System.currentTimeMillis() > bid.getExpireTimestamp()) {
                metrics.vastFailedResponseCount(-1, -1, NO_BID_FOUND).incr();
                return CompletableFuture.completedFuture(defaultXml);
            }
            log.debug("For adTagUrid {}, received bid {}, ", bidCacheKey.getKey(), bid);

            Integer publisherAppId = bid.getPublisherAppId();
            long abmUserId = bid.getAbmUserId();
            Integer networkId = bid.getNetworkId();

            metrics.vastRequestCount(networkId, publisherAppId).incr();

            String adm = null;
            if (bid.getExtKeyValues().get(ADM) != null) {
                adm = bid.getExtKeyValues().get(ADM).getValue();
                log.debug("For abmUserId={}, adTagUrid={}, networkId={}, index={}, received adm={}, ", abmUserId, bidCacheKey.getKey(), networkId, index, adm);
            }

            return loadAdmWithIndex(bidCacheKey.getKey(), bid).thenApplyAsync(loadedAdm -> {
                String vast = constructEmptyVast();
                if (StringUtils.isEmpty(loadedAdm)) {
                    log.warn("No ADM due to developer error");
                    metrics.vastFailedResponseCount(networkId, publisherAppId, NO_ADM_FOUND).incr();
                } else {
                    ByteBuffer vastByteBuffer = ByteBuffer.wrap(loadedAdm.getBytes(StandardCharsets.UTF_8));
                    vast = decodeBuffer(vastByteBuffer);
                    if (isAmazonNetwork(networkId)) {
                        String cacheBuster = "&rnd=" + RandomStringUtils.randomNumeric(8);
                        // Add cacheBuster to the URL
                        vast += cacheBuster;
                    } else {
                        vast = vast.replace(AUCTION_PRICE_MACRO, bid.getPrice().toString());
                    }
                    metrics.vastSuccessResponseCount(networkId, publisherAppId).incr();
                    bid.setLoaded(true);
                    if (bid.getExpireTimestamp() - System.currentTimeMillis() < 5000) {
                        bid.setExpireTimestamp(System.currentTimeMillis() + 5000);
                        bidCacheV2.setBidWithExpire(bidCacheKey, bid);
                    } else {
                        bidCacheV2.setBid(bidCacheKey, bid);
                    }
                }
                long vastCallEnd = (timeProvider.getCurrentTimeNanos() - vastCallStart) / 1000000; // convert nanos to millisecond
                metrics.vastCallProcessingTime().sample(vastCallEnd);
                if (vastCallEnd > adsPubServerConfig.getVastProcessingOutlierTimeout()) {
                    metrics.vastProcessingTimeoutOutliers(networkId, publisherAppId, INTERNAL_TIMEOUT_ERROR).incr();
                }
                log.debug("For abmUserId={},Response VAST xml returned : {} ", abmUserId, vast);
                return vast;
            });
        }).exceptionally(ex -> {
            metrics.vastFailedResponseCount(-2, -2, INTERNAL_RUNTIME_ERROR_OTHER).incr();
            return constructEmptyVast();
        });
    }

    private String constructEmptyVast() {
        return IAB_EMPTY_VAST_RESPONSE;
    }

    private boolean isAmazonNetwork(int networkId) {
        return (AMAZON_NETWORK_ID == networkId);
    }

    public CompletableFuture<String> loadAdm(String bidCacheKey, Bid bid) {
        CompletableFuture<BidMeta> future = CompletableFuture.completedFuture(null);
        for (BidMetaStorage bidMetaStorage : adsPubServerConfig.getReadBidMetaFrom()) {
            if (bidMetaStorage == BidMetaStorage.SPANNER && bid.isSavedInSpanner() && bid.getAuctionId() != null && bid.getNetworkId() != null) {
                future = future.thenCompose(bidMeta -> {
                    if (bidMeta == null) {
                        long startTime = System.nanoTime();
                        metrics.spannerOperationCount(bid.getNetworkId().toString(), "read", "read").incr();
                        return spannerRepository.getBidMeta(bid.getAuctionId(), bid.getNetworkId()).handle((result, ex) -> {
                            metrics.spannerOperationCount(bid.getNetworkId().toString(), "read", "success").incr();
                            metrics.spannerOperationProcessingTime(bid.getNetworkId().toString(), "read").sample(System.nanoTime() - startTime);
                            return result;
                        });
                    }
                    return CompletableFuture.completedFuture(bidMeta);
                });
            } else if (bidMetaStorage == BidMetaStorage.BIGTABLE) {
                future = future.thenCompose(bidMeta -> {
                    if (bidMeta == null) {
                        long startTime = System.nanoTime();
                        metrics.bigtableOperationCount(bid.getNetworkId().toString(), "read", "read").incr();
                        return bidRepository.getBidMeta(bidCacheKey).handle((result, ex) -> {
                            metrics.bigtableOperationCount(bid.getNetworkId().toString(), "read", "success").incr();
                            metrics.bigtableOperationProcessingTime(bid.getNetworkId().toString(), "read").sample(System.nanoTime() - startTime);
                            return result;
                        });
                    }
                    return CompletableFuture.completedFuture(bidMeta);
                });
            }
        }
        return future.thenApply(bidMeta -> {
            if (bidMeta != null) {
                return StandardCharsets.UTF_8.decode(bidMeta.getAdm()).toString();
            }
            return null;
        });
    }

    public CompletableFuture<String> loadAdmWithIndex(String bidCacheKey, Bid bid) {
        CompletableFuture<BidMeta> future = CompletableFuture.completedFuture(null);
        for (BidMetaStorage bidMetaStorage : adsPubServerConfig.getReadBidMetaFrom()) {
            if (bidMetaStorage == BidMetaStorage.SPANNER && bid.isSavedInSpanner() && bid.getAuctionId() != null && bid.getNetworkId() != null) {
                future = future.thenCompose(bidMeta -> {
                    if (bidMeta == null) {
                        long startTime = System.nanoTime();
                        metrics.spannerOperationCount(bid.getNetworkId().toString(), "read", "read").incr();
                        return spannerRepository.getBidMetaByIndex(bid.getAuctionId(), bid.getNetworkId(), bid.getIndex()).handle((result, ex) -> {
                            metrics.spannerOperationCount(bid.getNetworkId().toString(), "read", "success").incr();
                            metrics.spannerOperationProcessingTime(bid.getNetworkId().toString(), "read").sample(System.nanoTime() - startTime);
                            return result;
                        });
                    }
                    return CompletableFuture.completedFuture(bidMeta);
                });
            } else if (bidMetaStorage == BidMetaStorage.BIGTABLE) {
                future = future.thenCompose(bidMeta -> {
                    if (bidMeta == null) {
                        long startTime = System.nanoTime();
                        metrics.bigtableOperationCount(bid.getNetworkId().toString(), "read", "read").incr();
                        return bidRepository.getBidMeta(bidCacheKey).handle((result, ex) -> {
                            metrics.bigtableOperationCount(bid.getNetworkId().toString(), "read", "success").incr();
                            metrics.bigtableOperationProcessingTime(bid.getNetworkId().toString(), "read").sample(System.nanoTime() - startTime);
                            return result;
                        });
                    }
                    return CompletableFuture.completedFuture(bidMeta);
                });
            }
        }
        return future.thenApply(bidMeta -> {
            if (bidMeta != null) {
                return StandardCharsets.UTF_8.decode(bidMeta.getAdm()).toString();
            }
            return null;
        });
    }

    public static String decodeBuffer(ByteBuffer buffer) {
        int length = buffer.limit() - buffer.position();
        int offset = buffer.position();
        char[] chars = new char[length];
        int index = 0;
        for (int i = 0; i < length; i++) {
            byte byte1 = buffer.get(offset + i);

            if ((byte1 & 0b10000000) == 0b00000000) { // 1-byte (0xxxxxxx)
                char c = (char) buffer.get(offset + i);
                if (c != '\\') {
                    chars[index++] = c;
                } else {
                    if (++i > length - 1) {
                        throw new IllegalArgumentException("Invalid escaping, end of string after '\\'");
                    }
                    c = (char) buffer.get(offset + i);
                    switch (c) {
                        // First, ones that are mapped
                        case 'b':
                            chars[index++] = '\b';
                            continue;
                        case 't':
                            chars[index++] = '\t';
                            continue;
                        case 'n':
                            chars[index++] = '\n';
                            continue;
                        case 'f':
                            chars[index++] = '\f';
                            continue;
                        case 'r':
                            chars[index++] = '\r';
                            continue;
                            // And these are to be returned as they are
                        case '"':
                        case '/':
                        case '\\':
                            chars[index++] = c;
                            continue;
                        case 'u': {
                            int value = 0;
                            for (int j = 0; j < 4; ++j) {
                                if (++i >= length) {
                                    throw new IllegalArgumentException("Invalid hex escaping");
                                }
                                int ch = buffer.get(offset + i);
                                int digit = CharTypes.charToHex(ch);
                                if (digit < 0) {
                                    throw new IllegalArgumentException("Unexpected a hex-digit for character escape sequence '" + (ch & 0xFF) + "'");
                                }
                                value = (value << 4) | digit;
                            }
                            chars[index++] = (char) value;
                            break;
                        }
                        default:
                            throw new IllegalArgumentException("Error decoding escaped character '" + c + "'");
                    }
                }
            } else if ((byte1 & 0b11100000) == 0b11000000) { // First byte must start with 110xxxxx
                byte byte2 = buffer.get(offset + i + 1);
                if ((byte2 & 0b11000000) != 0b10000000) { // Second byte must start with 10xxxxxx
                    throw new IllegalArgumentException("Invalid 2-byte UTF-8 sequence");
                }
                chars[index++] = decodeTwoByteUtf8(byte1, byte2);
                i = i + 1;
            } else if ((byte1 & 0b11110000) == 0b11100000) { // First byte must start with 1110xxxx
                byte byte2 = buffer.get(offset + i + 1);
                byte byte3 = buffer.get(offset + i + 2);
                if ((byte2 & 0b11000000) != 0b10000000 || // Second byte must start with 10xxxxxx
                        (byte3 & 0b11000000) != 0b10000000) { // Third byte must start with 10xxxxxx
                    throw new IllegalArgumentException("Invalid 3-byte UTF-8 sequence");
                }
                chars[index++] = decodeThreeByteUtf8(byte1, byte2, byte3);
                i = i + 2;
            } else if ((byte1 & 0b11111000) == 0b11110000) { // First byte must start with 11110xxx
                byte byte2 = buffer.get(offset + i + 1);
                byte byte3 = buffer.get(offset + i + 2);
                byte byte4 = buffer.get(offset + i + 3);
                if ((byte2 & 0b11000000) != 0b10000000 || // Second byte must start with 10xxxxxx
                        (byte3 & 0b11000000) != 0b10000000 || // Third byte must start with 10xxxxxx
                        (byte4 & 0b11000000) != 0b10000000) { // Fourth byte must start with 10xxxxxx
                    throw new IllegalArgumentException("Invalid 4-byte UTF-8 sequence");
                }
                char[] charPair = decodeFourByteUtf8(byte1, byte2, byte3, byte4);
                chars[index++] = charPair[0];
                chars[index++] = charPair[1];
                i = i + 3;
            }
        }
        return new String(chars, 0, index);
    }

    private static char decodeTwoByteUtf8(byte byte1, byte byte2) {
        // Extract bits from the 2-byte sequence
        int firstPart = byte1 & 0b00011111; // Keep only the last 5 bits from the first byte
        int secondPart = byte2 & 0b00111111; // Keep only the last 6 bits from the second byte

        // Combine the bits to form the Unicode code point
        int codePoint = (firstPart << 6) | secondPart;

        // Convert the code point to a character
        return (char) codePoint;
    }

    private static char decodeThreeByteUtf8(byte byte1, byte byte2, byte byte3) {
        // Extract bits from the 3-byte sequence
        int firstPart = byte1 & 0b00001111; // Keep only the last 4 bits from the first byte
        int secondPart = byte2 & 0b00111111; // Keep only the last 6 bits from the second byte
        int thirdPart = byte3 & 0b00111111; // Keep only the last 6 bits from the third byte

        // Combine the bits to form the Unicode code point
        int codePoint = (firstPart << 12) | (secondPart << 6) | thirdPart;

        // Convert the code point to a character
        return (char) codePoint; // For 3-byte sequences, this will be a valid char
    }

    private static char[] decodeFourByteUtf8(byte byte1, byte byte2, byte byte3, byte byte4) {
        // Combine the bits to form the Unicode code point
        int firstPart = byte1 & 0b00000111; // Keep only the last 3 bits from the first byte
        int secondPart = byte2 & 0b00111111; // Keep only the last 6 bits from the second byte
        int thirdPart = byte3 & 0b00111111; // Keep only the last 6 bits from the third byte
        int fourthPart = byte4 & 0b00111111; // Keep only the last 6 bits from the fourth byte

        // Combine the bits to form the Unicode code point
        int codePoint = (firstPart << 18) | (secondPart << 12) | (thirdPart << 6) | fourthPart;

        // Convert the code point to a character array
        return Character.toChars(codePoint); // Handles surrogate pairs if needed
    }

    public static String decodeBuffer(CharBuffer buffer) {
        int length = buffer.limit() - buffer.position();
        int offset = buffer.position();
        char[] chars = new char[length];
        int index = 0;
        for (int i = 0; i < length; i++) {
            char c = buffer.get(offset + i);
            if (c != '\\') {
                chars[index++] = c;
            } else {
                if (++i > length - 1) {
                    throw new IllegalArgumentException("Invalid escaping, end of string after '\\'");
                }
                c = buffer.get(offset + i);
                switch (c) {
                    // First, ones that are mapped
                    case 'b':
                        chars[index++] = '\b';
                        continue;
                    case 't':
                        chars[index++] = '\t';
                        continue;
                    case 'n':
                        chars[index++] = '\n';
                        continue;
                    case 'f':
                        chars[index++] = '\f';
                        continue;
                    case 'r':
                        chars[index++] = '\r';
                        continue;
                        // And these are to be returned as they are
                    case '"':
                    case '/':
                    case '\\':
                        chars[index++] = c;
                        continue;
                    case 'u': {
                        int value = 0;
                        for (int j = 0; j < 4; ++j) {
                            if (++i >= length) {
                                throw new IllegalArgumentException("Invalid hex escaping");
                            }
                            int ch = buffer.get(offset + i);
                            int digit = CharTypes.charToHex(ch);
                            if (digit < 0) {
                                throw new IllegalArgumentException("Unexpected a hex-digit for character escape sequence '" + (ch & 0xFF) + "'");
                            }
                            value = (value << 4) | digit;
                        }
                        chars[index++] = (char) value;
                        break;
                    }
                    default:
                        throw new IllegalArgumentException("Error decoding escaped character '" + c + "'");
                }
            }
        }
        return new String(chars, 0, index);
    }
}
