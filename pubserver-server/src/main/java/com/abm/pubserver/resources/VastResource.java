package com.abm.pubserver.resources;

import com.abm.auction.bid.cache.BidCache;
import com.abm.auction.bid.model.Bid;
import com.abm.auction.bid.model.BidCacheKey;
import com.abm.auction.bid.model.BidKeyValue;
import com.abm.mediation.view.NetworkResult;
import com.abm.pubserver.cache.CacheFacade;
import com.abm.pubserver.config.AdsPubServerConfig;
import com.abm.pubserver.config.BidMetaStorage;
import com.abm.pubserver.config.DefaultHttpConfig;
import com.abm.pubserver.meters.CacheableMetrics;
import com.abm.pubserver.net.AsyncHttpFetcherProvider;
import com.abm.pubserver.util.VastFetcher;
import com.abm.ssp.common.data.bigtable.BidMeta;
import com.abm.ssp.common.data.bigtable.repository.BidRepository;
import com.abm.ssp.common.data.spanner.repository.SpannerRepository;
import com.fasterxml.jackson.core.io.CharTypes;
import com.king.pflight.config.StaticConfig;
import com.king.pflight.core.util.TimeProvider;
import lombok.extern.slf4j.Slf4j;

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
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import static com.abm.auction.bid.model.BidSource.CACHE;
import static com.abm.auction.bid.model.BidStatus.ERROR;
import static com.abm.pubserver.constants.Constants.*;

@Slf4j
@Path("/v1/vast")
@Produces(MediaType.APPLICATION_XML)
@XmlAccessorType(XmlAccessType.FIELD)
public class VastResource {

    private BidCache bidCache;
    private CacheFacade cacheFacade;
    private TimeProvider timeProvider;
    private final AsyncHttpFetcherProvider provider;
    private DefaultHttpConfig httpConfig;
    private AdsPubServerConfig adsPubServerConfig;
    private final CacheableMetrics metrics;
    private final BidRepository bidRepository;
    private final SpannerRepository spannerRepository;

    @Inject
    public VastResource(BidCache bidCache,
                        CacheFacade cacheFacade,
                        CacheableMetrics metrics,
                        TimeProvider timeProvider,
                        AsyncHttpFetcherProvider provider,
                        BidRepository bidRepository,
                        SpannerRepository spannerRepository,
                        StaticConfig staticConfig) {
        this.metrics = metrics;
        this.bidCache = bidCache;
        this.cacheFacade = cacheFacade;
        this.timeProvider = timeProvider;
        this.provider = provider;
        this.bidRepository = bidRepository;
        this.spannerRepository = spannerRepository;
        this.adsPubServerConfig = staticConfig.get("adspubserver", AdsPubServerConfig.class);
        this.httpConfig = staticConfig.get("httpconfig.amazon", DefaultHttpConfig.class);
        httpConfig.setName("amazon");
    }

    @GET
    public CompletableFuture<String> getVast(@QueryParam("adtagurid") String vastAdTagUrid) {

        metrics.apiRequestCount(VAST_API_METER_NAME).incr();

        long vastCallStart = timeProvider.getCurrentTimeNanos();

        BidCacheKey bidCacheKey = new BidCacheKey(vastAdTagUrid);

        CompletableFuture<Bid> cachedBid = bidCache.getBid(bidCacheKey);

        return cachedBid.thenApplyAsync(bid -> {
            String xml = constructEmptyVast();

            if (bid == null || System.currentTimeMillis() > bid.getExpireTimestamp()) {
                metrics.vastFailedResponseCount(-1, -1, NO_BID_FOUND).incr();
                return xml;
            }
            log.debug("For adTagUrid {}, received bid {}, ", vastAdTagUrid, bid);

            boolean admHasVast = Optional.ofNullable(bid.getExtKeyValues().get(TAG_ADM_HAS_VAST))
                    .map(BidKeyValue::getValue)
                    .map(Boolean::parseBoolean)
                    .orElse(false);

            Integer publisherAppId = bid.getPublisherAppId();
            long abmUserId = bid.getAbmUserId();
            Integer networkId = bid.getNetworkId();

            try {
                NetworkResult network = cacheFacade.getNetworkById(networkId);
                metrics.vastRequestCount(networkId, publisherAppId).incr();

                if (admHasVast || isPangleNetwork(networkId) || isMicrosoftNetwork(networkId) || isTradeDeskNetwork(networkId)
                        || isMagniteNetwork(networkId) || isSmartclipNetwork(networkId)) { //Verizon: if adm key of bid ext has VAST, return VAST as it is
                    String adm = null;
                    if (bid.getExtKeyValues().get(ADM) != null) {
                        adm = bid.getExtKeyValues().get(ADM).getValue();
                        log.debug("For abmUserId={}, adTagUrid={}, networkId={}, received adm={}, ", abmUserId, vastAdTagUrid, networkId, adm);
                    }

                    if (isPangleNetwork(networkId) || isMicrosoftNetwork(networkId) || isTradeDeskNetwork(networkId)
                            || isMagniteNetwork(networkId) || isSmartclipNetwork(networkId)) {
                        adm = loadAdm(bidCacheKey.getKey(), bid).get();
                    }

                    if (adm == null || adm.length() == 0) {
                        log.warn("No ADM due to developer error");
                        metrics.vastFailedResponseCount(networkId, publisherAppId, NO_ADM_FOUND).incr();
                    } else {
                        ByteBuffer vastByteBuffer = ByteBuffer.wrap(adm.getBytes(StandardCharsets.UTF_8));
                        xml = decodeBuffer(vastByteBuffer);
                        xml = xml.replace(AUCTION_PRICE_MACRO, bid.getPrice().toString());
                        metrics.vastSuccessResponseCount(networkId, publisherAppId).incr();
                    }
                } else { // amazon or other demand source , where we need to fetch Vast using url
                    xml = VastFetcher.getVast(provider, httpConfig, bid, network,
                            vastAdTagUrid, adsPubServerConfig);

                    if (xml == null || xml.length() == 0) {
                        metrics.vastFailedResponseCount(networkId, publisherAppId, INTERNAL_MARSHALLING_ERROR).incr();
                        xml = constructEmptyVast();
                    } else {
                        metrics.vastSuccessResponseCount(networkId, publisherAppId).incr();
                    }
                    log.debug("For abmUserId={}, adTagUrid={}, networkId={}, call returned Vast={}, ", abmUserId, vastAdTagUrid, networkId, xml);
                }
                bid.setLoaded(true);
                if (bid.getExpireTimestamp() - System.currentTimeMillis() < 5000) {
                    bid.setExpireTimestamp(bid.getExpireTimestamp() + 5000);
                }
                bidCache.setBid(bidCacheKey, bid);
                long vastCallEnd = (timeProvider.getCurrentTimeNanos() - vastCallStart) / 1000000; // convert nanos to millisecond
                metrics.vastCallProcessingTime().sample(vastCallEnd);
                if (vastCallEnd > adsPubServerConfig.getVastProcessingOutlierTimeout()) {
                    metrics.vastProcessingTimeoutOutliers(networkId, publisherAppId, INTERNAL_TIMEOUT_ERROR).incr();
                }
            } catch (Exception e) {
                log.error("For abmUserId=" + abmUserId + ", networkId=" + networkId + String.format(" -- Error building a valid Vast: %s", e), e);
                metrics.vastFailedResponseCount(networkId, publisherAppId, INTERNAL_RUNTIME_ERROR).incr();
                xml = constructEmptyVast();
            }

            log.debug("For abmUserId={},Response VAST xml returned : {} ", abmUserId, xml);
            return xml;

        }).exceptionally(ex -> {
            metrics.vastFailedResponseCount(-2, -2, INTERNAL_RUNTIME_ERROR_OTHER).incr();
            return constructEmptyVast();
        });
    }

    private String constructEmptyVast() {
        return IAB_EMPTY_VAST_RESPONSE;
    }

    private boolean isPangleNetwork(String networkName) {
        return PANGLE.equalsIgnoreCase(networkName);
    }

    private boolean isPangleNetwork(int networkId) {
        return (PANGLE_NETWORK_ID == networkId);
    }

    private boolean isMicrosoftNetwork(String networkName) {
        return MICROSOFT.equalsIgnoreCase(networkName);
    }

    private boolean isMicrosoftNetwork(int networkId) {
        return (MICROSOFT_NETWORK_ID == networkId);
    }

    private boolean isTradeDeskNetwork(int networkId) {
        return (THETRADEDESK_NETWORK_ID == networkId);
    }

    private boolean isMagniteNetwork(int networkId) {
        return (MAGNITE_NETWORK_ID == networkId);
    }

    private boolean isSmartclipNetwork(String networkName) {
        return SMARTCLIP.equalsIgnoreCase(networkName);
    }

    private boolean isSmartclipNetwork(int networkId) {
        return (SMARTCLIP_NETWORK_ID == networkId);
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

    public static String decodeBuffer(ByteBuffer buffer) {
        int length = buffer.limit() - buffer.position();
        int offset = buffer.position();
        char[] chars = new char[length];
        int index = 0;
        for (int i = 0; i < length; i++) {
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
        }
        return new String(chars, 0, index);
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
