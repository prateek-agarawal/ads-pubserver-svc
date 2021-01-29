package com.abm.beacon.service;

import com.abm.beacon.bridgesvc.EventTrackingRequest;
import com.abm.beacon.bridgesvc.BeaconServerEventTracker;
import com.abm.beacon.cache.BeaconCache;
import com.abm.beacon.constants.LogMessages;
import com.abm.beacon.meters.AdsBeaconMeterApi;
import com.abm.beacon.model.Beacon;
import com.abm.beacon.model.BeaconEvent;
import com.google.inject.Inject;
import com.king.constants.EventParameters;
import com.king.constants.EventType;
import com.king.metrics.metering.Counter;
import com.king.pflight.core.util.StringUtil;
import lombok.extern.slf4j.Slf4j;

import static com.abm.beacon.constants.Constants.COMMA;
import static com.abm.beacon.constants.Constants.SURVEY;

@Slf4j
public class BeaconService {

    private final BeaconServerEventTracker beaconServerEventTracker;
    private BeaconCache beaconCache;
    Counter invalidBeaconPixelEventsCount;
    Counter beaconPixelEventsCount;

    @Inject
    public BeaconService(BeaconServerEventTracker beaconServerEventTracker, BeaconCache beaconCache, AdsBeaconMeterApi adsBeaconMeterApi) {
        this.beaconServerEventTracker = beaconServerEventTracker;
        this.beaconCache= beaconCache;
        this.invalidBeaconPixelEventsCount = adsBeaconMeterApi.invalidBeaconPixelEventsCount();
        this.beaconPixelEventsCount = adsBeaconMeterApi.beaconPixelEventsCount();
    }

    public void processBeaconEvent(BeaconEvent beaconEvent){

        beaconPixelEventsCount.incr();

        Beacon beaconDef = beaconCache.get(beaconEvent.getBeaconDefinitionId());
        if(beaconDef != null){
            if(beaconDef.getEventType().equalsIgnoreCase(SURVEY)){
                trackSurveyBeacon(beaconEvent, beaconDef);
            }else{
                trackEngagementBeacon(beaconEvent, beaconDef);
            }
        }else{
            invalidBeaconPixelEventsCount.incr();
            log.error(LogMessages.BEACONSERVER01.getMessage(beaconEvent.getBeaconDefinitionId()));
        }
    }

    private void trackEngagementBeacon(BeaconEvent beaconEvent, Beacon beaconDef) {
        StringBuilder namesList = new StringBuilder();
        StringBuilder valuesList = new StringBuilder();

        if(!beaconEvent.getBeaconParams().isEmpty()){
            beaconEvent.getBeaconParams().forEach((k,v)->
            {
                if(beaconDef.getBeaconParams().containsKey(k)){
                    namesList.append(k).append(COMMA);
                    valuesList.append(v).append(COMMA);
                }
            });
            if (namesList.length() > 0) {
                namesList.deleteCharAt(namesList.lastIndexOf(COMMA));
                valuesList.deleteCharAt(valuesList.lastIndexOf(COMMA));
            }
        }

        EventParameters eventParams = EventType.KnnAdBeaconEngagement(beaconEvent.getCoreUserId(),
                beaconEvent.getBeaconDefinitionId(),
                beaconEvent.getApp(),
                beaconEvent.getPlatform(),
                beaconEvent.getOrderId(),
                beaconEvent.getLineItemId(),
                beaconEvent.getCreativeId(),
                namesList.toString(),
                valuesList.toString());
        trackEvent(EventType.KnnAdBeaconEngagement, eventParams, beaconEvent.getPublisherAppId());
    }

    private void trackSurveyBeacon(BeaconEvent beaconEvent, Beacon beaconDef) {
        StringBuilder namesList = new StringBuilder();
        StringBuilder valuesList = new StringBuilder();

        if(!beaconEvent.getBeaconParams().isEmpty()){
            beaconEvent.getBeaconParams().forEach((k,v)->
            {
                if(beaconDef.getBeaconParams().containsKey(k)){
                    namesList.append(k).append(COMMA);
                    valuesList.append(v).append(COMMA);
                }
            });
            if (namesList.length() > 0) {
                namesList.deleteCharAt(namesList.lastIndexOf(COMMA));
                valuesList.deleteCharAt(valuesList.lastIndexOf(COMMA));
            }
        }

        EventParameters eventParams = EventType.KnnAdBeaconSurvey(beaconEvent.getCoreUserId(),
                beaconEvent.getBeaconDefinitionId(),
                beaconEvent.getApp(),
                beaconEvent.getPlatform(),
                beaconEvent.getOrderId(),
                beaconEvent.getLineItemId(),
                beaconEvent.getCreativeId(),
                namesList.toString(),
                valuesList.toString());
        trackEvent(EventType.KnnAdBeaconSurvey, eventParams, beaconEvent.getPublisherAppId());
    }

    private void trackEvent(long eventType, EventParameters eventParams, int publisherAppId) {
        EventTrackingRequest request = new EventTrackingRequest();
        request.publisherAppId = publisherAppId;
        request.eventType = eventType;
        request.eventParams = eventParams;
        beaconServerEventTracker.sendBridgeRequest(request);
    }
}
