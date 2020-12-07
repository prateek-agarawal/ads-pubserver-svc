package com.abm.beacon.resources;

import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.QueryParam;
import javax.ws.rs.core.Response;

@Path("/beacon/v1")
public class BeaconResource {

    @POST
    public Response saveBeacon(@QueryParam("bid") int beaconId, @QueryParam("uid") String userId){
        return Response.status(200).entity("In saveBeacon").build();
    }
}
