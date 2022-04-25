package com.abm.pubserver.resources;

import static com.abm.pubserver.constants.Constants.ADM;
import static com.abm.pubserver.constants.Constants.IAB_EMPTY_VAST_RESPONSE;
import static com.abm.pubserver.constants.Constants.INTERNAL_MARSHALLING_ERROR;
import static com.abm.pubserver.constants.Constants.INTERNAL_RUNTIME_ERROR;
import static com.abm.pubserver.constants.Constants.INTERNAL_RUNTIME_ERROR_OTHER;
import static com.abm.pubserver.constants.Constants.INTERNAL_TIMEOUT_ERROR;
import static com.abm.pubserver.constants.Constants.NETWORK_VAST_NOT_APPLICABLE;
import static com.abm.pubserver.constants.Constants.NO_ADM_FOUND;
import static com.abm.pubserver.constants.Constants.NO_BID_FOUND;
import static com.abm.pubserver.constants.Constants.TAG_ADM_HAS_VAST;
import static com.abm.pubserver.constants.Constants.VAST_API_METER_NAME;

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
import com.abm.pubserver.meters.CacheableMetrics;
import com.abm.pubserver.model.vast.enums.VastRequestStatus;
import com.abm.pubserver.net.AsyncHttpFetcherProvider;
import com.abm.pubserver.util.VastFetcher;
import com.abm.ssp.common.data.bigtable.SspBigtableDataClient;
import com.google.cloud.bigtable.data.v2.models.Row;
import com.google.cloud.bigtable.data.v2.models.RowCell;
import com.king.constants.EventType;
import com.king.pflight.core.config.StaticConfig;
import com.king.pflight.core.util.TimeProvider;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import javax.inject.Inject;
import javax.ws.rs.GET;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.QueryParam;
import javax.ws.rs.core.MediaType;
import javax.xml.bind.annotation.XmlAccessType;
import javax.xml.bind.annotation.XmlAccessorType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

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
    private final SspBigtableDataClient sspBigtableDataClient;

    @Inject
    public VastResource(BidCache bidCache, CacheFacade cacheFacade,
                        CacheableMetrics metrics, TimeProvider timeProvider,
                        PubServerEventTracker trackingManager,
                        AsyncHttpFetcherProvider provider,
                        SspBigtableDataClient sspBigtableDataClient,
                        StaticConfig staticConfig) {
        this.metrics = metrics;
        this.bidCache = bidCache;
        this.cacheFacade = cacheFacade;
        this.trackingManager = trackingManager;
        this.timeProvider = timeProvider;
        this.provider = provider;
        this.sspBigtableDataClient = sspBigtableDataClient;
        this.adsPubServerConfig = staticConfig.get("adspubserver", AdsPubServerConfig.class);
        this.httpConfig = staticConfig.get("httpconfig.amazon", DefaultHttpConfig.class);
        httpConfig.setName("amazon");
    }

    @GET
    public CompletableFuture<String> getVast(@QueryParam("adtagurid") String vastAdTagUrid) {

        metrics.apiRequestCount(VAST_API_METER_NAME).incr();

        long vastCallStart = timeProvider.getCurrentTimeNanos();

        BidCacheKey bidCacheKey = new BidCacheKey(vastAdTagUrid);

        String vastXml = readVast(bidCacheKey.getKey());
        CompletableFuture<Bid> cachedBid = bidCache.getBid(bidCacheKey);

        return cachedBid.thenApplyAsync(bid -> {
            String xml = constructEmptyVast();
            int status = VastRequestStatus.SUCCESS.code;

            if (bid == null || System.currentTimeMillis() > bid.getExpireTimestamp()) {
                metrics.vastFailedResponseCount(-1, -1, NO_BID_FOUND).incr();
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
                    metrics.vastFailedResponseCount(networkId, publisherAppId, NETWORK_VAST_NOT_APPLICABLE).incr();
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
                        metrics.vastFailedResponseCount(networkId, publisherAppId, NO_ADM_FOUND).incr();
                        status = VastRequestStatus.FAIL.code;
                    } else {
                        xml = adm;
                        metrics.vastSuccessResponseCount(networkId, publisherAppId).incr();
                    }
                } else { // amazon or other demand source , where we need to fetch Vast using url
                    xml = VastFetcher.getVast(provider, httpConfig,bid,  network,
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
                long vastCallEnd = (timeProvider.getCurrentTimeNanos() - vastCallStart) / 1000000; // convert nanos to millsecs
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
            sendVastRequestEvent(abmUserId, vastAdTagUrid, publisherAppId, status, bid.getCustomerEnv());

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
        return "Amazon".equalsIgnoreCase(networkName) || "Verizon".equalsIgnoreCase(networkName);
    }

    private String readVast(String bidCacheKey) {
        try {
            Row row = sspBigtableDataClient.getBigtableDataClient().readRow("bid-test", bidCacheKey);
            String vastXml = extractVast(row);
            if (vastXml != null) {
                return vastXml;
            }
        } catch (Exception e) {
            LOGGER.warn("Exception reading vast bidKey={}", bidCacheKey, e);
            throw new RuntimeException("Error reading vast", e);
        }
        return null;
    }

    private String extractVast(Row row) {
        if (row != null) {
            List<RowCell> cells = row.getCells("cf1", "vast");
            if (cells.size() > 0) {
                return String.valueOf(cells.get(0).getValue());
            }
        }
        return null;
    }
}