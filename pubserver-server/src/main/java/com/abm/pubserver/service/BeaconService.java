package com.abm.pubserver.service;

import com.abm.pubserver.bridgesvc.EventTrackingRequest;
import com.abm.pubserver.bridgesvc.BeaconServerEventTracker;
import com.abm.pubserver.cache.AppSetupCache;
import com.abm.pubserver.cache.BeaconCache;
import com.abm.pubserver.constants.LogMessages;
import com.abm.pubserver.exception.EventValidationException;
import com.abm.pubserver.meters.AdsBeaconMeterApi;
import com.abm.pubserver.model.AppSetupResult;
import com.abm.pubserver.model.Beacon;
import com.abm.pubserver.model.BeaconEvent;
import com.google.inject.Inject;
import com.king.constants.EventParameters;
import com.king.constants.EventType;
import com.king.metrics.metering.Counter;
import lombok.extern.slf4j.Slf4j;

import static com.abm.pubserver.constants.Constants.COMMA;
import static com.abm.pubserver.constants.Constants.SURVEY;

@Slf4j
public class BeaconService {

    private final BeaconServerEventTracker beaconServerEventTracker;
    private BeaconCache beaconCache;
    private final AppSetupCache appSetupCache;
    Counter invalidBeaconPixelEventsCount;
    Counter beaconPixelEventsCount;

    @Inject
    public BeaconService(BeaconServerEventTracker beaconServerEventTracker, BeaconCache beaconCache, AppSetupCache appSetupCache, AdsBeaconMeterApi adsBeaconMeterApi) {
        this.beaconServerEventTracker = beaconServerEventTracker;
        this.beaconCache= beaconCache;
        this.appSetupCache =  appSetupCache;
        this.invalidBeaconPixelEventsCount = adsBeaconMeterApi.invalidBeaconPixelEventsCount();
        this.beaconPixelEventsCount = adsBeaconMeterApi.beaconPixelEventsCount();
    }

    public void processBeaconEvent(BeaconEvent beaconEvent) {
        boolean processBeacon =true;
        beaconPixelEventsCount.incr();
        Beacon beaconDef = beaconCache.get(beaconEvent.getBeaconDefinitionId());

        try{
            populateAndValidateBeaconEvent(beaconEvent, beaconEvent.getApiKey(), beaconDef);
        }catch(EventValidationException ex){
            invalidBeaconPixelEventsCount.incr();
            processBeacon = false;
            log.error(ex.getMessage());
        }

        if(processBeacon){
            if(beaconDef.getEventType().equalsIgnoreCase(SURVEY)){
                trackSurveyBeacon(beaconEvent, beaconDef);
            }else{
                trackEngagementBeacon(beaconEvent, beaconDef);
            }
        }
    }

    /**
     * Method to populate BeaconEvent with information based on apiKey from appSetup Cache and Validate the BeaconEvent
     * @param beaconEvent
     * @param apiKey
     */
    private void populateAndValidateBeaconEvent(BeaconEvent beaconEvent, String apiKey, Beacon beaconDef) throws EventValidationException {

        if(null == apiKey){
            throw new EventValidationException(LogMessages.BEACONSERVER03.getMessage());
        }

        AppSetupResult appSetupResult = appSetupCache.get(apiKey);
        if(null != appSetupResult){
            beaconEvent.setApp(appSetupResult.getAppName());
            beaconEvent.setPlatform(appSetupResult.getPlatform());
            beaconEvent.setPublisherAppId(appSetupResult.getKingAppId());
        }else{
            throw new EventValidationException(LogMessages.BEACONSERVER02.getMessage(apiKey));
        }

        if(null == beaconDef){
            throw new EventValidationException(LogMessages.BEACONSERVER01.getMessage(beaconEvent.getBeaconDefinitionId()));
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
