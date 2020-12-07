package com.abm.beacon.resources;

import javax.ws.rs.GET;
import javax.ws.rs.Path;
import javax.ws.rs.core.Response;

@Path("/sample")
public class SampleResource {

    @GET
    public Response get() {
        return Response.ok("hello world").build();
    }

}
