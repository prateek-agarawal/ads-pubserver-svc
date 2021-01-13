package com.abm.beacon.resources;

import javax.ws.rs.GET;
import javax.ws.rs.Path;
import javax.ws.rs.core.Response;

@Path("/beacon/status")
public class HealthCheckResource {

    @GET
    public Response getStatus(){
        return Response.status(200).entity("Server is Up ").build();
    }
}
