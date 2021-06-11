package com.abm.pubserver.bridgesvc;

import com.abm.pubserver.meters.CacheableMetrics;
import com.abm.pubserver.net.KingHttpResponse;
import com.abm.mediation.bridge.api.TrackRequest;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.inject.Inject;
import com.google.inject.Singleton;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;


@Singleton
public class EventTrackingUtil {
    private static final Logger log = LoggerFactory.getLogger(EventTrackingUtil.class);
    private static final Gson GSON = new GsonBuilder().create();
    private final BridgeClientManager bridgeClientManager;
    private final CacheableMetrics metrics;

    @Inject
    public EventTrackingUtil(BridgeClientManager bridgeClientManager, CacheableMetrics metrics) {
        this.bridgeClientManager = bridgeClientManager;
        this.metrics = metrics;
    }

    public CompletableFuture<KingHttpResponse> sendRequest(List<BridgeServiceRequest> trackingRequests) {
        List<BridgeJsonDecorator> params = new ArrayList<>();
        for (BridgeServiceRequest request : trackingRequests) {
            request.incrCounter();
            EventTrackingRequest trackingRequest = (EventTrackingRequest) request;
            params.add(decorateMediationEvent(trackingRequest));
        }
        byte[] content = GSON.toJson(params).getBytes();
        log.info("Calling Bridge Service to Track Events [{}]", GSON.toJson(params));
        return bridgeClientManager.doSecurePost(content);
    }

    private BridgeJsonDecorator decorateMediationEvent(EventTrackingRequest request) {
        metrics.bridgeSvcRequestCount().incr();
        BridgeJsonDecorator jsonDecorator = new BridgeJsonDecorator("TrackingApi.trackEvent");
        TrackRequest bridgeTrackRequest = new TrackRequest();
        bridgeTrackRequest.eventType = request.eventType;
        int paramsSize = request.eventParams.getLegacyList().size();
        bridgeTrackRequest.publisherAppId = request.publisherAppId;
        bridgeTrackRequest.eventParams = request.eventParams.getLegacyList().subList(1, paramsSize).stream().map(String::valueOf).toArray(String[]::new);
        jsonDecorator.addParameter(bridgeTrackRequest);
        return jsonDecorator;
    }

}