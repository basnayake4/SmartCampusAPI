package com.smartcampus.resource;

import javax.ws.rs.GET;
import javax.ws.rs.POST;
import javax.ws.rs.Produces;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import java.util.Map;

/**
 * A sub-resource returned when the parent sensor does not exist.
 * Any HTTP method on this resource returns 404 with a clean JSON body.
 */
@Produces(MediaType.APPLICATION_JSON)
public class NotFoundResource {

    private final String message;

    public NotFoundResource(String message) {
        this.message = message;
    }

    @GET
    public Response notFound() {
        return Response.status(Response.Status.NOT_FOUND)
                .entity(Map.of("error", message))
                .build();
    }

    @POST
    public Response notFoundPost() {
        return Response.status(Response.Status.NOT_FOUND)
                .entity(Map.of("error", message))
                .build();
    }
}
