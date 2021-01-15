package com.abm.beacon.service;

import com.abm.beacon.bridgesvc.EventTrackingRequest;
import com.abm.beacon.bridgesvc.BeaconServerEventTracker;
import com.abm.beacon.cache.BeaconCache;
import com.abm.beacon.meters.AdsBeaconMeterApi;
import com.abm.beacon.model.Beacon;
import com.abm.beacon.model.BeaconRequest;
import com.google.inject.Inject;
import com.king.constants.EventParameters;
import com.king.constants.EventType;
import com.king.metrics.metering.Counter;
import lombok.extern.slf4j.Slf4j;

import static com.abm.beacon.constants.Constants.COMMA;

@Slf4j
public class BeaconService {

    private final BeaconServerEventTracker beaconServerEventTracker;
    private BeaconCache beaconCache;
    Counter invalidBeaconPixelsCount;

    @Inject
    public BeaconService(BeaconServerEventTracker beaconServerEventTracker, BeaconCache beaconCache, AdsBeaconMeterApi adsBeaconMeterApi) {
        this.beaconServerEventTracker = beaconServerEventTracker;
        this.beaconCache= beaconCache;
        this.invalidBeaconPixelsCount = adsBeaconMeterApi.invalidBeaconPixelsCount();
    }

    public void processBeacon(BeaconRequest beaconRequest){

        Beacon beaconDef = beaconCache.get(beaconRequest.getBeaconDefinitionId());

        if(beaconDef != null){
            StringBuilder namesList = new StringBuilder();
            StringBuilder valuesList = new StringBuilder();

            beaconRequest.getBeaconParams().forEach((k,v)->
            {
                if(beaconDef.getBeaconParams().containsKey(k)){
                    namesList.append(k).append(COMMA);
                    valuesList.append(v).append(COMMA);
                }
            });
            namesList.deleteCharAt(namesList.lastIndexOf(COMMA));
            valuesList.deleteCharAt(valuesList.lastIndexOf(COMMA));

            EventParameters eventParams = EventType.KnnAdBeacon(beaconRequest.beaconDefinitionId,namesList.toString(),valuesList.toString());
            trackEvent(EventType.KnnAdBeacon, eventParams, beaconRequest.getPublisherId());
        }else{
            invalidBeaconPixelsCount.incr();
        }
    }

    private void trackEvent(long eventType, EventParameters eventParams, int publisherId) {
        EventTrackingRequest request = new EventTrackingRequest();
        request.publisherAppId = publisherId;
        request.eventType = eventType;
        request.eventParams = eventParams;
        beaconServerEventTracker.sendBridgeRequest(request);
    }
}
