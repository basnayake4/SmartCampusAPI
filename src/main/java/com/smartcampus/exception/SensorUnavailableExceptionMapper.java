package com.smartcampus.exception;

import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import javax.ws.rs.ext.ExceptionMapper;
import javax.ws.rs.ext.Provider;
import java.util.Map;

/**
 * Part 5.3 - Maps SensorUnavailableException to HTTP 403 Forbidden.
 * Triggered when posting a reading to a sensor in MAINTENANCE or OFFLINE state.
 */
@Provider
public class SensorUnavailableExceptionMapper implements ExceptionMapper<SensorUnavailableException> {

    @Override
    public Response toResponse(SensorUnavailableException exception) {
        return Response.status(Response.Status.FORBIDDEN)
                .type(MediaType.APPLICATION_JSON)
                .entity(Map.of(
                    "error", "403 Forbidden",
                    "message", exception.getMessage(),
                    "hint", "Only sensors with ACTIVE status can receive new readings."
                ))
                .build();
    }
}
