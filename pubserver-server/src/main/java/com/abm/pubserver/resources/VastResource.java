package com.abm.pubserver.resources;

import com.abm.auction.bid.cache.BidCache;
import com.abm.auction.bid.model.Bid;
import com.abm.auction.bid.model.BidCacheKey;
import com.abm.auction.bid.model.BidKeyValue;
import com.abm.mediation.view.NetworkResult;
import com.abm.pubserver.bridgesvc.EventTrackingRequest;
import com.abm.pubserver.bridgesvc.PubServerEventTracker;
import com.abm.pubserver.cache.CacheFacade;
import com.abm.pubserver.config.AdsPubServerConfig;
import com.abm.pubserver.config.DefaultHttpConfig;
import com.abm.pubserver.meters.CacheableMetrics;
import com.abm.pubserver.model.vast.enums.VastRequestStatus;
import com.abm.pubserver.net.AsyncHttpFetcherProvider;
import com.abm.pubserver.util.VastFetcher;
import com.abm.ssp.common.data.bigtable.repository.BidRepository;
import com.fasterxml.jackson.core.io.CharTypes;
import com.king.constants.EventType;
import com.king.pflight.config.StaticConfig;
import com.king.pflight.core.util.TimeProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.inject.Inject;
import javax.ws.rs.GET;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.QueryParam;
import javax.ws.rs.core.MediaType;
import javax.xml.bind.annotation.XmlAccessType;
import javax.xml.bind.annotation.XmlAccessorType;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import static com.abm.pubserver.constants.Constants.*;

@Path("/v1/vast")
@Produces(MediaType.APPLICATION_XML)
@XmlAccessorType(XmlAccessType.FIELD)
public class VastResource {
    private static final Logger LOGGER = LoggerFactory.getLogger(VastResource.class);

    private BidCache bidCache;
    private CacheFacade cacheFacade;
    private PubServerEventTracker trackingManager;
    private TimeProvider timeProvider;
    private final AsyncHttpFetcherProvider provider;
    private DefaultHttpConfig httpConfig;
    private AdsPubServerConfig adsPubServerConfig;
    private final CacheableMetrics metrics;
    private final BidRepository bidRepository;

    @Inject
    public VastResource(BidCache bidCache, CacheFacade cacheFacade,
                        CacheableMetrics metrics, TimeProvider timeProvider,
                        PubServerEventTracker trackingManager,
                        AsyncHttpFetcherProvider provider,
                        BidRepository bidRepository,
                        StaticConfig staticConfig) {
        this.metrics = metrics;
        this.bidCache = bidCache;
        this.cacheFacade = cacheFacade;
        this.trackingManager = trackingManager;
        this.timeProvider = timeProvider;
        this.provider = provider;
        this.bidRepository = bidRepository;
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
            int status = VastRequestStatus.SUCCESS.code;

            if (bid == null || System.currentTimeMillis() > bid.getExpireTimestamp()) {
                metrics.vastFailedResponseCount(-1, -1, NO_BID_FOUND).incr();
                return xml;
            }
            debug("For adTagUrid {}, received bid {}, ", vastAdTagUrid, bid);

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

//                if (!isNetworkVastApplicable(network.getName())) { // !(amazon,verizon)
//                    LOGGER.error("For abmUserId={}, networkId={}, Vast requested for Invalid network ", abmUserId, networkId);
//                    metrics.vastFailedResponseCount(networkId, publisherAppId, NETWORK_VAST_NOT_APPLICABLE).incr();
//                    return xml;
//                }

                if (admHasVast || isPangleNetwork(networkId) || isMicrosoftNetwork(networkId) || isTradeDeskNetwork(networkId)
                        || isMagniteNetwork(networkId) || isSmartclipNetwork(networkId)) { //Verizon: if adm key of bid ext has VAST, return VAST as it is
                    String adm = null;
                    if (bid.getExtKeyValues().get(ADM) != null) {
                        adm = bid.getExtKeyValues().get(ADM).getValue();
                        debug("For abmUserId={}, adTagUrid={}, networkId={}, received adm={}, ", abmUserId, vastAdTagUrid, networkId, adm);
                    }

                    if (isPangleNetwork(networkId) || isMicrosoftNetwork(networkId) || isTradeDeskNetwork(networkId)
                            || isMagniteNetwork(networkId) || isSmartclipNetwork(networkId)) {
                        adm = bidRepository.getAdm(bidCacheKey.getKey()).get();
                    }

                    if (adm == null || adm.length() == 0) {
                        LOGGER.warn("No ADM due to developer error");
                        metrics.vastFailedResponseCount(networkId, publisherAppId, NO_ADM_FOUND).incr();
                        status = VastRequestStatus.FAIL.code;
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
                        status = VastRequestStatus.FAIL.code;
                        xml = constructEmptyVast();
                    } else {
                        metrics.vastSuccessResponseCount(networkId, publisherAppId).incr();
                    }
                    if (LOGGER.isDebugEnabled()) {
                        LOGGER.debug("For abmUserId={}, adTagUrid={}, networkId={}, call returned Vast={}, ", abmUserId, vastAdTagUrid, networkId, xml);
                    }
                }
                bid.setLoaded(true);
                bidCache.setBid(bidCacheKey, bid);
                long vastCallEnd = (timeProvider.getCurrentTimeNanos() - vastCallStart) / 1000000; // convert nanos to millisecond
                metrics.vastCallProcessingTime().sample(vastCallEnd);
                if (vastCallEnd > adsPubServerConfig.getVastProcessingOutlierTimeout()) {
                    metrics.vastProcessingTimeoutOutliers(networkId, publisherAppId, INTERNAL_TIMEOUT_ERROR).incr();
                }
            } catch (Exception e) {
                LOGGER.error("For abmUserId=" + abmUserId + ", networkId=" + networkId + String.format(" -- Error building a valid Vast: %s", e), e);
                metrics.vastFailedResponseCount(networkId, publisherAppId, INTERNAL_RUNTIME_ERROR).incr();
                status = VastRequestStatus.FAIL.code;
                xml = constructEmptyVast();
            }
            // Per a conversation with Nagesh, not needed
            //sendVastRequestEvent(abmUserId, vastAdTagUrid, publisherAppId, status, bid.getCustomerEnv());

            debug("For abmUserId={},Response VAST xml returned : {} ", xml);
            return xml;

        }).exceptionally(ex -> {
            metrics.vastFailedResponseCount(-2, -2, INTERNAL_RUNTIME_ERROR_OTHER).incr();
            return constructEmptyVast();
        });
    }

    private String constructEmptyVast() {
        return IAB_EMPTY_VAST_RESPONSE;
    }


    private void sendVastRequestEvent(Long userId, String adTagUriId, Integer publisherAppId, int status, String customerEnv) {
        EventTrackingRequest trackRequest = new EventTrackingRequest(customerEnv);
        trackRequest.publisherAppId = publisherAppId;
        trackRequest.eventType = EventType.KnnAdMediationVastRequest1;
        trackRequest.eventParams = EventType.KnnAdMediationVastRequest1(userId, adTagUriId, String.valueOf(status));

        trackingManager.submitTrackingRequest(trackRequest);

        if (LOGGER.isDebugEnabled()) {
            LOGGER.debug("Logged VAST request Event for PublisherAppId [{}] and eventParams [{}]", trackRequest.publisherAppId, trackRequest.eventParams);
        }
    }

    private void debug(String baseMessage, Object... messages) {
        if (LOGGER.isDebugEnabled()) {
            LOGGER.debug(baseMessage, messages);
        }
    }

    private boolean isNetworkVastApplicable(String networkName) {
        return "Amazon".equalsIgnoreCase(networkName) || "Verizon".equalsIgnoreCase(networkName) || isPangleNetwork(networkName) || isMicrosoftNetwork(networkName) || isSmartclipNetwork(networkName);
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
}
