package com.smartcampus.resource;

import javax.ws.rs.GET;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.core.MediaType;

@Path("/test/trigger-500")
@Produces(MediaType.APPLICATION_JSON)
public class TestResource {

    @GET
    public String triggerError() {
        String s = null;
        return s.toUpperCase(); // Deliberately throws NullPointerException
    }
}