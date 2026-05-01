package com.smartcampus.exception;

import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import javax.ws.rs.ext.ExceptionMapper;
import javax.ws.rs.ext.Provider;
import java.util.Map;

/**
 * Part 5.1 - Maps RoomNotEmptyException to HTTP 409 Conflict.
 * Triggered when a DELETE is attempted on a room that still has sensors.
 */
@Provider
public class RoomNotEmptyExceptionMapper implements ExceptionMapper<RoomNotEmptyException> {

    @Override
    public Response toResponse(RoomNotEmptyException exception) {
        return Response.status(Response.Status.CONFLICT)
                .type(MediaType.APPLICATION_JSON)
                .entity(Map.of(
                    "error", "409 Conflict",
                    "message", exception.getMessage(),
                    "hint", "Remove or reassign all sensors from this room before deleting it."
                ))
                .build();
    }
}
