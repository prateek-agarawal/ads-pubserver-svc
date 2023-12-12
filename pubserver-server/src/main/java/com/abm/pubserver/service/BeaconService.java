package com.abm.pubserver.service;

import com.abm.mediation.view.AppSetupResult;
import com.abm.mediation.view.Beacon;
import com.abm.pubserver.bridgesvc.EventTrackingRequest;
import com.abm.pubserver.bridgesvc.PubServerEventTracker;
import com.abm.pubserver.cache.AppSetupCache;
import com.abm.pubserver.cache.BeaconCache;
import com.abm.pubserver.config.GrpcTrackingConfig;
import com.abm.pubserver.constants.LogMessages;
import com.abm.pubserver.exception.EventValidationException;
import com.abm.pubserver.meters.CacheableMetrics;
import com.abm.pubserver.model.BeaconEvent;
import com.abm.pubserver.tracking.TrackingGrpcClientManager;
import com.google.inject.Inject;
import com.king.constants.EventParameters;
import com.king.constants.EventType;
import com.king.constants.SignInSource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;

import static com.abm.pubserver.constants.Constants.COMMA;
import static com.abm.pubserver.constants.Constants.SURVEY;

@Slf4j
public class BeaconService {

    private final PubServerEventTracker beaconServerEventTracker;
    private BeaconCache beaconCache;
    private final AppSetupCache appSetupCache;
    private final CacheableMetrics metrics;
    private final TrackingGrpcClientManager trackingGrpcClientManager;
    private final GrpcTrackingConfig grpcTrackingConfig;

    @Inject
    public BeaconService(PubServerEventTracker beaconServerEventTracker, BeaconCache beaconCache, AppSetupCache appSetupCache, CacheableMetrics metrics, TrackingGrpcClientManager trackingGrpcClientManager, GrpcTrackingConfig grpcTrackingConfig) {
        this.beaconServerEventTracker = beaconServerEventTracker;
        this.beaconCache = beaconCache;
        this.appSetupCache = appSetupCache;
        this.metrics = metrics;
        this.trackingGrpcClientManager = trackingGrpcClientManager;
        this.grpcTrackingConfig = grpcTrackingConfig;
    }

    public void processBeaconEvent(BeaconEvent beaconEvent) {
        boolean processBeacon = true;
        metrics.beaconPixelEventsCount().incr();
        Beacon beaconDef = beaconCache.get(beaconEvent.getBeaconDefinitionId());

        try {
            populateAndValidateBeaconEvent(beaconEvent, beaconDef);
        } catch (EventValidationException ex) {
            metrics.invalidBeaconPixelEventsCount().incr();
            processBeacon = false;
            log.error(ex.getMessage());
        }

        if (processBeacon) {
            if (beaconDef.getEventType().equalsIgnoreCase(SURVEY)) {
                trackSurveyBeacon(beaconEvent, beaconDef);
            } else {
                trackEngagementBeacon(beaconEvent, beaconDef);
            }
        }
    }

    /**
     * Method to populate BeaconEvent with information based on apiKey from appSetup Cache and Validate the BeaconEvent
     *
     * @param beaconEvent
     * @param beaconDef
     */
    private void populateAndValidateBeaconEvent(BeaconEvent beaconEvent, Beacon beaconDef) throws EventValidationException {

        if (StringUtils.isEmpty(beaconEvent.getApiKey())) {
            throw new EventValidationException(LogMessages.BEACONSERVER03.getMessage(beaconEvent.getLineItemId(), beaconEvent.getCreativeId()));
        }

        if (null == beaconDef) {
            throw new EventValidationException(LogMessages.BEACONSERVER01.getMessage(beaconEvent.getBeaconDefinitionId(), beaconEvent.getLineItemId(), beaconEvent.getCreativeId()));
        }

        AppSetupResult appSetupResult = appSetupCache.get(beaconEvent.getApiKey());
        if (null != appSetupResult) {
            beaconEvent.setPlatform(appSetupResult.getPlatform());
            beaconEvent.setPublisherAppId(appSetupResult.getKingAppId());
        } else {
            throw new EventValidationException(LogMessages.BEACONSERVER02.getMessage(beaconEvent.getApiKey(), beaconEvent.getLineItemId(), beaconEvent.getCreativeId()));
        }

    }

    private void trackEngagementBeacon(BeaconEvent beaconEvent, Beacon beaconDef) {
        StringBuilder namesList = new StringBuilder();
        StringBuilder valuesList = new StringBuilder();

        if (!beaconEvent.getBeaconParams().isEmpty()) {
            beaconEvent.getBeaconParams().forEach((k, v) ->
            {
                if (beaconDef.getBeaconParams().containsKey(k)) {
                    namesList.append(k).append(COMMA);
                    valuesList.append(v).append(COMMA);
                }
            });
            if (namesList.length() > 0) {
                namesList.deleteCharAt(namesList.lastIndexOf(COMMA));
                valuesList.deleteCharAt(valuesList.lastIndexOf(COMMA));
            }
        }

        EventParameters eventParams = EventType.KnnAdBeaconEngagement2(beaconEvent.getCoreUserId(),
                beaconEvent.getBeaconDefinitionId(),
                beaconEvent.getApiKey(),
                beaconEvent.getPlatform(),
                beaconDef.getTemplate(),
                beaconEvent.getOrderId(),
                beaconEvent.getLineItemId(),
                beaconEvent.getCreativeId(),
                namesList.toString(),
                valuesList.toString());
        if (grpcTrackingConfig.isEnabled()) {
            AppSetupResult appSetupResult = appSetupCache.get(beaconEvent.getApiKey());
            String customerEnv = appSetupResult.getCustomerEnv();
            String coreUserId = String.valueOf(beaconEvent.coreUserId);
            grpcTrackEvent(eventParams, beaconEvent.getPublisherAppId(), coreUserId, beaconEvent.getApiKey(), " ", 0L, customerEnv);
        } else {
            trackEvent(EventType.KnnAdBeaconEngagement2, eventParams, beaconEvent.getPublisherAppId());
        }
    }

    private void trackSurveyBeacon(BeaconEvent beaconEvent, Beacon beaconDef) {
        StringBuilder namesList = new StringBuilder();
        StringBuilder valuesList = new StringBuilder();

        if (!beaconEvent.getBeaconParams().isEmpty()) {
            beaconEvent.getBeaconParams().forEach((k, v) ->
            {
                if (beaconDef.getBeaconParams().containsKey(k)) {
                    namesList.append(k).append(COMMA);
                    valuesList.append(v).append(COMMA);
                }
            });
            if (namesList.length() > 0) {
                namesList.deleteCharAt(namesList.lastIndexOf(COMMA));
                valuesList.deleteCharAt(valuesList.lastIndexOf(COMMA));
            }
        }

        EventParameters eventParams = EventType.KnnAdBeaconSurvey4(beaconEvent.getCoreUserId(),
                beaconEvent.getBeaconDefinitionId(),
                beaconEvent.getApiKey(),
                beaconEvent.getPlatform(),
                beaconDef.getTemplate(),
                beaconEvent.getOrderId(),
                beaconEvent.getLineItemId(),
                beaconEvent.getCreativeId(),
                beaconEvent.getQuestion(),
                beaconEvent.getResponse(),
                namesList.toString(),
                valuesList.toString());
        if (grpcTrackingConfig.isEnabled()) {
            AppSetupResult appSetupResult = appSetupCache.get(beaconEvent.getApiKey());
            String customerEnv = appSetupResult.getCustomerEnv();
            String coreUserId = String.valueOf(beaconEvent.coreUserId);
            grpcTrackEvent(eventParams, beaconEvent.getPublisherAppId(), coreUserId, beaconEvent.getApiKey(), " ", 0L, customerEnv);
        } else {
            trackEvent(EventType.KnnAdBeaconSurvey4, eventParams, beaconEvent.getPublisherAppId());
        }
    }

    private void trackEvent(long eventType, EventParameters eventParams, int publisherAppId) {
        EventTrackingRequest request = new EventTrackingRequest();
        request.publisherAppId = publisherAppId;
        request.eventType = eventType;
        request.eventParams = eventParams;
        beaconServerEventTracker.submitTrackingRequest(request);
    }

    private void grpcTrackEvent(EventParameters eventParameters, int appId, String userId, String apiKey, String ifa,
                                long uacid, String customerEnv) {
        long seqId = System.currentTimeMillis();
        try {
            int signInSourceId = SignInSource.BACK_END.getId();
            String signInSource = String.valueOf(signInSourceId);
            log.debug("Sending request with sequence id {} ...", seqId);
            trackingGrpcClientManager.sendEvent(seqId, eventParameters, appId, userId, apiKey, ifa, uacid,
                            customerEnv, signInSource)
                    .thenAccept(response -> {
                        if (response == null || response.size() == 0) {
                            log.debug("Unsuccessful event tracking request via grpc tracking svc with sequenceId {}, userId {}, eventName {}, customer env {}", seqId, userId, eventParameters.getEventName(), customerEnv);
                        } else {
                            log.debug("Successful event tracking via grpc tracking svc with sequenceId {}, userId {}, eventName {}, customer env {}", seqId, userId, eventParameters.getEventName(), customerEnv);
                        }
                    });
        } catch (Exception e) {
            metrics.grpcTrackingSvcFailedCallCount(customerEnv).incr();
            log.error("Exception occurred while trying to track event: sequenceId={}, userId={}, eventName={}", seqId, userId, eventParameters.getEventName(), e);
        }
    }
}
