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

import static com.abm.pubserver.constants.Constants.*;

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
                               @QueryParam(QUESTION_1) String question1,
                               @QueryParam(QUESTION_2) String question2,
                               @QueryParam(QUESTION_3) String question3,
                               @QueryParam(QUESTION_4) String question4,
                               @QueryParam(QUESTION_5) String question5){
        BeaconEvent beaconEvent = new BeaconEvent();
        beaconEvent.setBeaconDefinitionId(beaconId);
        if(StringUtils.isNotEmpty(coreUserId)){
            beaconEvent.setCoreUserId(UserIdEncryptionUtil.decrypt(coreUserId));
        }
        beaconEvent.setOrderId(orderId);
        beaconEvent.setCreativeId(creativeId);
        beaconEvent.setLineItemId(lineItemId);
        beaconEvent.setApiKey(apiKey);

        beaconEvent.setQuestion1(question1);
        beaconEvent.setQuestion2(question2);
        beaconEvent.setQuestion3(question3);
        beaconEvent.setQuestion4(question4);
        beaconEvent.setQuestion5(question5);

        Map<String, Object> params = new HashMap<>();
        if(StringUtils.isNotEmpty(clientTimeStamp)){
            params.put(TIMESTAMP, clientTimeStamp);
        }
        if(StringUtils.isNotEmpty(placement)){
            params.put(PLACEMENT, placement);
        }

        beaconEvent.setBeaconParams(params);

        beaconService.processBeaconEvent(beaconEvent);
        return Response.status(Response.Status.OK).build();
    }

}
