package com.abm.beacon.resources;

import com.abm.beacon.model.BeaconRequest;
import com.abm.beacon.service.BeaconService;

import javax.inject.Inject;
import javax.ws.rs.GET;
import javax.ws.rs.Path;
import javax.ws.rs.QueryParam;
import javax.ws.rs.core.Response;
import java.util.HashMap;
import java.util.Map;

import static com.abm.beacon.constants.Constants.*;

@Path("/beacon")
public class BeaconResource {

    private final BeaconService beaconService;

    @Inject
    public BeaconResource(BeaconService beaconService) {
        this.beaconService = beaconService;
    }

    @GET
    public Response saveBeacon(@QueryParam(BID) int beaconId,
                               @QueryParam(UID) String userId,
                               @QueryParam(PLATFORM) String platform,
                               @QueryParam(TIMESTAMP) String clientTimeStamp,
                               @QueryParam(APP) String app,
                               @QueryParam(PLACEMENT) String placement,
                               @QueryParam(PUBLISHERID) int publisherId){
        BeaconRequest request = new BeaconRequest();
        request.setBeaconDefinitionId(beaconId);
        request.setPublisherId(publisherId);

        Map<String, String> params = new HashMap<>();
        params.put(UID, userId);
        params.put(PLATFORM, platform);
        params.put(TIMESTAMP, clientTimeStamp);
        params.put(APP, app);
        params.put(PLACEMENT, placement);
        request.setBeaconParams(params);

        beaconService.processBeacon(request);
        return Response.status(200).build();
    }
}
