package com.abm.pubserver.resources;

import com.abm.pubserver.model.BeaconEvent;
import com.abm.pubserver.service.BeaconService;
import com.abm.pubserver.util.UserIdEncryptionUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;

import javax.inject.Inject;
import javax.ws.rs.GET;
import javax.ws.rs.Path;
import javax.ws.rs.QueryParam;
import javax.ws.rs.core.Response;
import java.util.HashMap;
import java.util.Map;

import static com.abm.pubserver.constants.Constants.BID;
import static com.abm.pubserver.constants.Constants.EVENT;
import static com.abm.pubserver.constants.Constants.UID;
import static com.abm.pubserver.constants.Constants.TIMESTAMP;
import static com.abm.pubserver.constants.Constants.ORDER_ID;
import static com.abm.pubserver.constants.Constants.CREATIVE_ID;
import static com.abm.pubserver.constants.Constants.LINE_ITEM_ID;
import static com.abm.pubserver.constants.Constants.API_KEY;
import static com.abm.pubserver.constants.Constants.PLACEMENT;
import static com.abm.pubserver.constants.Constants.QUESTION;
import static com.abm.pubserver.constants.Constants.RESPONSE;

@Path("/beacon")
@Slf4j
public class BeaconResource {

    private final BeaconService beaconService;

    @Inject
    public BeaconResource(BeaconService beaconService) {
        this.beaconService = beaconService;
    }

    @GET
    public Response saveBeacon(@QueryParam(BID) int beaconId,
                               @QueryParam(UID) String coreUserId,
                               @QueryParam(TIMESTAMP) String clientTimeStamp,
                               @QueryParam(ORDER_ID) long orderId,
                               @QueryParam(CREATIVE_ID) long creativeId,
                               @QueryParam(LINE_ITEM_ID) long lineItemId,
                               @QueryParam(API_KEY) String apiKey,
                               @QueryParam(PLACEMENT) String placement,
                               @QueryParam(EVENT) String event,
                               @QueryParam(QUESTION) String question,
                               @QueryParam(RESPONSE) String response){
        BeaconEvent beaconEvent = new BeaconEvent();
        beaconEvent.setBeaconDefinitionId(beaconId);
        if(StringUtils.isNotEmpty(coreUserId)){
            beaconEvent.setCoreUserId(UserIdEncryptionUtil.decrypt(coreUserId));
        }
        beaconEvent.setOrderId(orderId);
        beaconEvent.setCreativeId(creativeId);
        beaconEvent.setLineItemId(lineItemId);
        beaconEvent.setApiKey(apiKey);

        beaconEvent.setQuestion(question);
        beaconEvent.setResponse(response);

        Map<String, Object> params = new HashMap<>();
        if(StringUtils.isNotEmpty(clientTimeStamp)){
            params.put(TIMESTAMP, clientTimeStamp);
        }
        if(StringUtils.isNotEmpty(placement)){
            params.put(PLACEMENT, placement);
        }
        if(StringUtils.isNotEmpty(event)){
            params.put(EVENT, event);
        }

        beaconEvent.setBeaconParams(params);

        beaconService.processBeaconEvent(beaconEvent);
        return Response.status(Response.Status.OK).build();
    }

}
