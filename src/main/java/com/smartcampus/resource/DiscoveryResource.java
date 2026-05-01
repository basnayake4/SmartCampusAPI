package com.smartcampus.resource;

import javax.ws.rs.GET;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Part 1 Task 2 - Discovery Endpoint
 * GET /api/v1  ->  Returns API metadata and navigation links (HATEOAS).
 */
@Path("/")
@Produces(MediaType.APPLICATION_JSON)
public class DiscoveryResource {

    @GET
    public Response discover() {
        Map<String, Object> discovery = new LinkedHashMap<>();
        discovery.put("api", "Smart Campus Sensor & Room Management API");
        discovery.put("version", "1.0");
        discovery.put("contact", "admin@smartcampus.ac.uk");
        discovery.put("description", "RESTful API for managing campus rooms and IoT sensors.");

        // HATEOAS-style links - clients can navigate without external docs
        Map<String, String> links = new LinkedHashMap<>();
        links.put("self",    "/api/v1");
        links.put("rooms",   "/api/v1/rooms");
        links.put("sensors", "/api/v1/sensors");
        discovery.put("_links", links);

        return Response.ok(discovery).build();
    }
}
