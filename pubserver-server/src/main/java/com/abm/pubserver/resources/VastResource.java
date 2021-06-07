package com.abm.pubserver.resources;

import com.abm.mediation.cache.BidCache;
import com.abm.mediation.model.Bid;
import com.abm.mediation.model.BidCacheKey;
import com.abm.mediation.model.BidExtValue;
import com.abm.mediation.view.NetworkResult;
import com.abm.pubserver.bridgesvc.EventTrackingRequest;
import com.abm.pubserver.bridgesvc.PubServerEventTracker;
import com.abm.pubserver.cache.CacheFacade;
import com.abm.pubserver.config.AdsPubServerConfig;
import com.abm.pubserver.config.DefaultHttpConfig;
import com.abm.pubserver.meters.GenericMeterCache;
import com.abm.pubserver.meters.NetworkAndApp;
import com.abm.pubserver.meters.PubServerMeterApi;
import com.abm.pubserver.model.vast.enums.VastRequestStatus;
import com.abm.pubserver.net.AsyncHttpFetcherProvider;
import com.abm.pubserver.util.VastFetcher;
import com.king.constants.EventType;
import com.king.metrics.metering.Counter;
import com.king.metrics.metering.Sampler;
import com.king.pflight.core.config.StaticConfig;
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
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import static com.abm.pubserver.constants.Constants.ADM;
import static com.abm.pubserver.constants.Constants.INTERNAL_RUNTIME_ERROR;
import static com.abm.pubserver.constants.Constants.INTERNAL_RUNTIME_ERROR_OTHER;
import static com.abm.pubserver.constants.Constants.NETWORK_VAST_NOT_APPLICABLE;
import static com.abm.pubserver.constants.Constants.NO_ADM_FOUND;
import static com.abm.pubserver.constants.Constants.NO_BID_FOUND;
import static com.abm.pubserver.constants.Constants.TAG_ADM_HAS_VAST;
import static com.abm.pubserver.constants.Constants.VAST_API_METER_NAME;
import static com.abm.pubserver.constants.Constants.INTERNAL_TIMEOUT_ERROR;
import static com.abm.pubserver.constants.Constants.IAB_EMPTY_VAST_RESPONSE;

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

    private Counter apiRequestCount;
    private GenericMeterCache<NetworkAndApp, Counter> vastSuccessResponseCount;
    private GenericMeterCache<NetworkAndApp, Counter> vastFailedResponseCount;
    private GenericMeterCache<NetworkAndApp, Counter> vastProcessingTimeoutOutliers;
    private Sampler vastCallProcessingTime;
    private PubServerMeterApi meterApi;
    private static final NetworkAndApp NO_BID_FOUND_KEY = new NetworkAndApp(-1, -1);
    private static final NetworkAndApp INTERNAL_RUNTIME_ERROR_OTHER_KEY = new NetworkAndApp(-2, -2);

    @Inject
    public VastResource(BidCache bidCache, CacheFacade cacheFacade,
                        PubServerMeterApi pubServerMeterApi, TimeProvider timeProvider,
                        PubServerEventTracker trackingManager,
                        AsyncHttpFetcherProvider provider,
                        StaticConfig staticConfig) {
        this.meterApi = pubServerMeterApi;
        this.bidCache = bidCache;
        this.cacheFacade = cacheFacade;
        this.trackingManager = trackingManager;
        this.timeProvider = timeProvider;
        this.apiRequestCount = pubServerMeterApi.apiRequestCount(VAST_API_METER_NAME);
        this.vastSuccessResponseCount = new GenericMeterCache<>();
        this.vastFailedResponseCount = new GenericMeterCache<>();
        this.vastProcessingTimeoutOutliers = new GenericMeterCache<>();
        this.vastCallProcessingTime = pubServerMeterApi.vastCallProcessingTime();
        this.provider = provider;
        this.adsPubServerConfig = staticConfig.get("adspubserver", AdsPubServerConfig.class);
        this.httpConfig = staticConfig.get("httpconfig.amazon", DefaultHttpConfig.class);
        httpConfig.setName("amazon");
    }

    @GET
    public CompletableFuture<String> getVast(@QueryParam("adtagurid") String vastAdTagUrid) {

        apiRequestCount.incr();

        long vastCallStart = timeProvider.getCurrentTimeNanos();

        BidCacheKey bidCacheKey = new BidCacheKey(vastAdTagUrid);

        CompletableFuture<Bid> cachedBid = bidCache.getBid(bidCacheKey);

        return cachedBid.thenApplyAsync(bid -> {
            String xml = constructEmptyVast();
            int status = VastRequestStatus.SUCCESS.code;

            if (bid == null || System.currentTimeMillis() > bid.getExpireTimestamp()) {
                vastFailedResponseCount.getMeter(NO_BID_FOUND_KEY, () -> meterApi.vastFailedResponseCount(-1, -1, NO_BID_FOUND))
                        .incr();
                return xml;
            }
            debug("For adTagUrid {}, received bid {}, ", vastAdTagUrid, bid);

            boolean admHasVast = Optional.ofNullable(bid.getExt().get(TAG_ADM_HAS_VAST))
                    .map(BidExtValue::getValue)
                    .map(Boolean::parseBoolean)
                    .orElse(false);

            Integer publisherAppId = bid.getPublisherAppId();
            long abmUserId = bid.getAbmUserId();
            Integer networkId = bid.getNetworkId();

            try {
                NetworkResult network = cacheFacade.getNetworkById(networkId);

                if (!isNetworkVastApplicable(network.getName())) { // !(amazon,verizon)
                    LOGGER.error("For abmUserId={}, networkId={}, Vast requested for Invalid network ", abmUserId, networkId);
                    vastFailedResponseCount.getMeter(new NetworkAndApp(networkId, publisherAppId), () -> meterApi.vastFailedResponseCount(networkId, publisherAppId, NETWORK_VAST_NOT_APPLICABLE))
                            .incr();
                    return xml;
                }

                if (admHasVast) { //Verizon: if adm key of bid ext has VAST, return VAST as it is
                    String adm = null;
                    if (bid.getExt().get(ADM) != null) {
                        adm = bid.getExt().get(ADM).getValue();
                        debug("For abmUserId={}, adTagUrid={}, networkId={}, received adm={}, ", abmUserId, vastAdTagUrid, networkId, adm);
                    }
                    if (adm == null || adm.length() == 0) {
                        LOGGER.warn("No ADM due to developer error");
                        vastFailedResponseCount.getMeter(new NetworkAndApp(networkId, publisherAppId),
                                () -> meterApi.vastFailedResponseCount(networkId, publisherAppId, NO_ADM_FOUND))
                                .incr();
                        status = VastRequestStatus.FAIL.code;
                    } else {
                        xml = adm;
                        vastSuccessResponseCount.getMeter(new NetworkAndApp(networkId, publisherAppId),
                                () -> meterApi.vastSuccessResponseCount(networkId, publisherAppId))
                                .incr();
                    }
                } else { // amazon or other demand source , where we need to fetch Vast using url
                    xml = VastFetcher.getVast(provider, httpConfig,bid,  network,
                            vastAdTagUrid, adsPubServerConfig);

                    if (xml == null || xml.length() == 0) {
                        status = VastRequestStatus.FAIL.code;
                        xml = constructEmptyVast();
                    }
                    if (LOGGER.isDebugEnabled()) {
                        LOGGER.debug("For abmUserId={}, adTagUrid={}, networkId={}, call returned Vast={}, ", abmUserId, vastAdTagUrid, networkId, xml);
                    }
                }
                vastCallProcessingTime.sample(timeProvider.getCurrentTimeNanos() - vastCallStart);
                long vastCallEnd = (timeProvider.getCurrentTimeNanos() - vastCallStart) / 1000000; // convert nanos to millsecs
                vastCallProcessingTime.sample(vastCallEnd);
                if (vastCallEnd > adsPubServerConfig.getVastProcessingOutlierTimeout()) {
                    vastProcessingTimeoutOutliers.getMeter(new NetworkAndApp(networkId, publisherAppId),
                            () -> meterApi.vastProcessingTimeoutOutliers(networkId, publisherAppId, INTERNAL_TIMEOUT_ERROR))
                            .incr();
                }
            } catch (Exception e) {
                LOGGER.error("For abmUserId=" + abmUserId + ", networkId=" + networkId + String.format(" -- Error building a valid Vast: %s", e), e);
                vastFailedResponseCount.getMeter(new NetworkAndApp(networkId, publisherAppId),
                        () -> meterApi.vastFailedResponseCount(networkId, publisherAppId, INTERNAL_RUNTIME_ERROR))
                        .incr();
                status = VastRequestStatus.FAIL.code;
                xml = constructEmptyVast();
            }
            sendVastRequestEvent(abmUserId, vastAdTagUrid, publisherAppId, status, bid.getCustomerEnv());

            debug("For abmUserId={},Response VAST xml returned : {} ", xml);
            return xml;

        }).exceptionally(ex -> {
            vastFailedResponseCount.getMeter(INTERNAL_RUNTIME_ERROR_OTHER_KEY,
                    () -> meterApi.vastFailedResponseCount(-2, -2, INTERNAL_RUNTIME_ERROR_OTHER))
                    .incr();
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
        return "Amazon".equalsIgnoreCase(networkName) || "Verizon".equalsIgnoreCase(networkName);
    }

}