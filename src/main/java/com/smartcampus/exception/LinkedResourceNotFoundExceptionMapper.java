package com.smartcampus.exception;

import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import javax.ws.rs.ext.ExceptionMapper;
import javax.ws.rs.ext.Provider;
import java.util.Map;

/**
 * Part 5.2 - Maps LinkedResourceNotFoundException to HTTP 422 Unprocessable Entity.
 * Triggered when a sensor references a roomId that doesn't exist.
 *
 * Why 422 over 404?
 * The request URI (/api/v1/sensors) is valid and was found.
 * The problem is inside the JSON body — a referenced roomId doesn't exist.
 * 404 means the requested resource path wasn't found, which is misleading here.
 * 422 communicates: "we understood your request but the content is semantically invalid."
 */
@Provider
public class LinkedResourceNotFoundExceptionMapper implements ExceptionMapper<LinkedResourceNotFoundException> {

    @Override
    public Response toResponse(LinkedResourceNotFoundException exception) {
        return Response.status(422) // 422 Unprocessable Entity
                .type(MediaType.APPLICATION_JSON)
                .entity(Map.of(
                    "error", "422 Unprocessable Entity",
                    "message", exception.getMessage(),
                    "hint", "Ensure the roomId in the request body corresponds to an existing room."
                ))
                .build();
    }
}
