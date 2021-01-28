package com.abm.beacon.resources;

import com.abm.beacon.cache.AppSetupCache;
import com.abm.beacon.constants.LogMessages;
import com.abm.beacon.model.AppSetupResult;
import com.abm.beacon.model.BeaconEvent;
import com.abm.beacon.service.BeaconService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;

import javax.inject.Inject;
import javax.ws.rs.GET;
import javax.ws.rs.Path;
import javax.ws.rs.QueryParam;
import javax.ws.rs.core.Response;
import java.util.HashMap;
import java.util.Map;

import static com.abm.beacon.constants.Constants.BID;
import static com.abm.beacon.constants.Constants.UID;
import static com.abm.beacon.constants.Constants.TIMESTAMP;
import static com.abm.beacon.constants.Constants.ORDER_ID;
import static com.abm.beacon.constants.Constants.CREATIVE_ID;
import static com.abm.beacon.constants.Constants.LINE_ITEM_ID;
import static com.abm.beacon.constants.Constants.API_KEY;
import static com.abm.beacon.constants.Constants.PLACEMENT;


@Path("/beacon")
@Slf4j
public class BeaconResource {

    private final BeaconService beaconService;
    private final AppSetupCache appSetupCache;

    @Inject
    public BeaconResource(BeaconService beaconService, AppSetupCache appSetupCache) {
        this.beaconService = beaconService;
        this.appSetupCache =  appSetupCache;
    }

    @GET
    public Response saveBeacon(@QueryParam(BID) int beaconId,
                               @QueryParam(UID) long coreUserId,
                               @QueryParam(TIMESTAMP) String clientTimeStamp,
                               @QueryParam(ORDER_ID) long orderId,
                               @QueryParam(CREATIVE_ID) long creativeId,
                               @QueryParam(LINE_ITEM_ID) long lineItemId,
                               @QueryParam(API_KEY) String apiKey,
                               @QueryParam(PLACEMENT) String placement){
        BeaconEvent request = new BeaconEvent();
        request.setBeaconDefinitionId(beaconId);
        request.setCoreUserId(coreUserId);
        request.setOrderId(orderId);
        request.setCreativeId(creativeId);
        request.setLineItemId(lineItemId);

        populateBeaconEvent(request, apiKey);

        Map<String, Object> params = new HashMap<>();
        if(StringUtils.isNotEmpty(clientTimeStamp)){
            params.put(TIMESTAMP, clientTimeStamp);
        }
        if(StringUtils.isNotEmpty(placement)){
            params.put(PLACEMENT, placement);
        }
        request.setBeaconParams(params);

        beaconService.processBeaconEvent(request);
        return Response.status(200).build();
    }

    /**
     * Method to populate beaconevent with information based on apiKey from appSetup Cache
     * @param beaconEvent
     * @param apiKey
     */
    private void populateBeaconEvent(BeaconEvent beaconEvent, String apiKey) {
        AppSetupResult appSetupResult = appSetupCache.get(apiKey);
        if(null != appSetupResult){
            beaconEvent.setApp(appSetupResult.getAppName());
            beaconEvent.setPlatform(appSetupResult.getPlatform());
            beaconEvent.setPublisherAppId(appSetupResult.getKingAppId());
        }else{
            log.error(LogMessages.BEACONSERVER02.getMessage(apiKey));
        }

    }
}
