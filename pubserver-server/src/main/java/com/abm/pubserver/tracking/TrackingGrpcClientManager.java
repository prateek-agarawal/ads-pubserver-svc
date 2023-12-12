package com.abm.pubserver.tracking;

import com.abm.builder.GRPCClientNettyBuilder;
import com.abm.pubserver.config.GrpcTrackingConfig;
import com.abm.pubserver.meters.CacheableMetrics;
import com.abm.tracking.client.EventTrackingClient;
import com.abm.tracking.client.EventTrackingResponse;
import com.abm.tracking.client.TrackerEvent;
import com.abm.tracking.client.TrackerEventUtil;
import com.abm.tracking.client.util.ClientBuilderUtil;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.inject.Inject;
import com.google.inject.Singleton;
import com.king.constants.EventParameters;
import com.king.constants.SignInSource;
import com.king.pflight.config.StaticConfig;
import lombok.extern.slf4j.Slf4j;

import java.util.concurrent.CompletableFuture;

/* grpc client default configs
 *     loadBalancer = true;
 *     retry = true;
 *     plaintext = false;
 *     enableStats = false;
 *     enableRecordRealTimeMetrics = false;
 *     enableRecordStartedRpcs = false;
 *     enableTracking = false;
 *     maxRetryAttempts = 3;
 *     double backoffMultiplier = 1.5d;
 *     long initialBackoffMs = 200;
 *     long maxBackoffMs = 2000;
 */

@Singleton
@Slf4j
public class TrackingGrpcClientManager {
    private static final Gson GSON = new GsonBuilder().create();
    private static final int trackingVersion = 1;

    private EventTrackingClient client;
    private final CacheableMetrics cacheableMetrics;
    private GrpcTrackingConfig grpcTrackingConfig;

    @Inject
    public TrackingGrpcClientManager(CacheableMetrics cacheableMetrics, StaticConfig staticConfig) {
        this.cacheableMetrics = cacheableMetrics;
        this.grpcTrackingConfig = staticConfig.get("tracking.grpc", GrpcTrackingConfig.class);
        String address = grpcTrackingConfig.getAddress();

        try {
            GRPCClientNettyBuilder<EventTrackingClient> builder = ClientBuilderUtil.getBuilder();
            this.client = builder.withAddress(address).withLoadBalancing().withEncryption().build();
        } catch (Exception e) {
            log.error("SEVERE: Unable to create Tracking Grpc client with {}. Aborting. {}, ", address, e.getMessage(), e);
        }
    }

    public CompletableFuture<EventTrackingResponse> sendEvent(long sequenceId, EventParameters eventParameters,
                                                              int appId, String userId, String apiKey, String ifa,
                                                              long uacid, String customerEnv, String signInSource) {
        int signInSourceId = SignInSource.BACK_END.getId();
        if (signInSource != null) {
            signInSourceId = Integer.parseInt(signInSource);
        }
        TrackerEvent[] eventBatch = eventParamsToTrackerEvent(sequenceId, eventParameters, appId, uacid, signInSourceId);
        cacheableMetrics.grpcTrackingSvcCallCount(customerEnv).incr();
        log.info("Sending Grpc Tracking Service an event with sequenceId {}, appId {}, userId {}, apiKey {}, ifa {}, " +
                "uacid {}, signInSource {}", sequenceId, appId, userId, apiKey, ifa, uacid, signInSourceId);
        return sendEvent(eventParameters.getEventName(), userId, apiKey, ifa, eventBatch, customerEnv);
    }

    private TrackerEvent[] eventParamsToTrackerEvent(long sequenceId, EventParameters eventParameters, int appId,
                                                     long uacid, int signInSourceId) {
        Object[] fields = new Object[eventParameters.size()];
        for (int i = 0; i < eventParameters.size(); i++) {
            fields[i] = eventParameters.get(i);
        }
        TrackerEvent trackerEvent = TrackerEventUtil.create(sequenceId, appId, signInSourceId,
                eventParameters.getEventType(), eventParameters.getEventName(), uacid, fields);
        return new TrackerEvent[]{trackerEvent};
    }

    public CompletableFuture<EventTrackingResponse> sendEvent(String eventName, String userId, String apiKey,
                                                              String deviceId, TrackerEvent[] eventBatch, String customerEnv) {
        return client.appTrack(trackingVersion, userId, apiKey, deviceId, eventBatch).handle((response, ex) -> {
            if (ex != null) {
                cacheableMetrics.grpcTrackingSvcExceptionResponseCallCount(customerEnv).incr();
                log.error("Exception occurred calling grpc event tracking svc for event {}, user {}: {}, {}",
                        eventName, userId, ex.getMessage(), ex.getCause());
                return null;
            }
            if (response == null) {
                cacheableMetrics.grpcTrackingSvcNullResponseCallCount(customerEnv).incr();
                log.error("Event Tracking Svc returned null response for event {}, user {}", eventName, userId);
                return null;
            } else {
                cacheableMetrics.grpcTrackingSvcSuccessCallCount(customerEnv).incr();
                log.debug("Successfull grpc tracking for event {}, user {}", eventName, userId);
                return response;
            }
        });
    }
}
