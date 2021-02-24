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
import static com.abm.pubserver.constants.Constants.UID;
import static com.abm.pubserver.constants.Constants.TIMESTAMP;
import static com.abm.pubserver.constants.Constants.ORDER_ID;
import static com.abm.pubserver.constants.Constants.CREATIVE_ID;
import static com.abm.pubserver.constants.Constants.LINE_ITEM_ID;
import static com.abm.pubserver.constants.Constants.API_KEY;
import static com.abm.pubserver.constants.Constants.IDFA;
import static com.abm.pubserver.constants.Constants.PLACEMENT;

@Path("/beacon")
@Slf4j
public class BeaconResource {

    private final BeaconService beaconService;
    private final UserIdEncryptionUtil userIdEncryptionUtil;

    @Inject
    public BeaconResource(BeaconService beaconService, UserIdEncryptionUtil userIdEncryptionUtil) {
        this.beaconService = beaconService;
        this.userIdEncryptionUtil = userIdEncryptionUtil;
    }

    @GET
    public Response saveBeacon(@QueryParam(BID) int beaconId,
                               @QueryParam(UID) String coreUserId,
                               @QueryParam(TIMESTAMP) String clientTimeStamp,
                               @QueryParam(ORDER_ID) long orderId,
                               @QueryParam(CREATIVE_ID) long creativeId,
                               @QueryParam(LINE_ITEM_ID) long lineItemId,
                               @QueryParam(API_KEY) String apiKey,
                               @QueryParam(IDFA) String idfa,
                               @QueryParam(PLACEMENT) String placement){
        BeaconEvent request = new BeaconEvent();
        request.setBeaconDefinitionId(beaconId);
        if(StringUtils.isNotEmpty(coreUserId)){
            request.setCoreUserId(userIdEncryptionUtil.decrypt(coreUserId));
        }
        request.setOrderId(orderId);
        request.setCreativeId(creativeId);
        request.setLineItemId(lineItemId);
        request.setApiKey(apiKey);

        Map<String, Object> params = new HashMap<>();
        if(StringUtils.isNotEmpty(clientTimeStamp)){
            params.put(TIMESTAMP, clientTimeStamp);
        }
        if(StringUtils.isNotEmpty(placement)){
            params.put(PLACEMENT, placement);
        }
        if(StringUtils.isNotEmpty(idfa)){
            params.put(IDFA, idfa);
        }
        request.setBeaconParams(params);

        beaconService.processBeaconEvent(request);
        return Response.status(200).build();
    }

}
