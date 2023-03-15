package com.abm.pubserver.resources;

import com.abm.pubserver.model.UserstoreEvent;
import com.abm.pubserver.service.UserstoreService;

import javax.inject.Inject;
import javax.ws.rs.GET;
import javax.ws.rs.Path;
import javax.ws.rs.QueryParam;
import javax.ws.rs.core.Response;

import static com.abm.pubserver.constants.Constants.*;

@Path("/v1/userstore")
public class UserstoreResource {

    private final UserstoreService userstoreService;

    @Inject
    public UserstoreResource(UserstoreService userstoreService) {
        this.userstoreService = userstoreService;
    }


    @GET
    public Response updateUserstore(@QueryParam(UID) String coreUserId,
                                    @QueryParam(API_KEY) String apiKey,
                                    @QueryParam(LINE_ITEM_ID) String lineItemId,
                                    @QueryParam(CREATIVE_ID) String creativeId,
                                    @QueryParam(AD_UNIT_ID) String adUnitId,
                                    @QueryParam(TIMESTAMP) String timestamp,
                                    @QueryParam(EVENT) String event) {
        UserstoreEvent userstoreEvent = new UserstoreEvent();
        userstoreEvent.setEvent(event);
        userstoreEvent.setApiKey(apiKey);
        userstoreEvent.setAdUnitId(adUnitId);
        userstoreEvent.setCoreUserId(coreUserId);
        userstoreEvent.setCreativeId(creativeId);
        userstoreEvent.setLineItemId(lineItemId);
        userstoreEvent.setTimestamp(timestamp);

        userstoreService.processRequest(userstoreEvent);
        return Response.status(Response.Status.OK).build();
    }
}
