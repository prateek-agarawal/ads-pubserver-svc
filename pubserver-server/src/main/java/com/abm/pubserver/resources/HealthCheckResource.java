package com.abm.pubserver.resources;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.core.Response;

@Path("/status")
public class HealthCheckResource {

    @GET
    public Response getStatus(){
        return Response.status(200).entity("Server is Up ").build();
    }
}
