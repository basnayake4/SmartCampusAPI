package com.smartcampus.exception;

import javax.ws.rs.WebApplicationException;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import javax.ws.rs.ext.ExceptionMapper;
import javax.ws.rs.ext.Provider;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Part 5.4 - Global Safety Net.
 * Catches ALL unhandled Throwables EXCEPT WebApplicationException
 * (which covers 404, 405 etc that JAX-RS handles itself).
 */
@Provider
public class GlobalExceptionMapper implements ExceptionMapper<Throwable> {

    private static final Logger LOGGER = Logger.getLogger(GlobalExceptionMapper.class.getName());

    @Override
    public Response toResponse(Throwable exception) {

        // If it is already a JAX-RS exception (404, 405, etc),
        // just let it pass through with its original status code
        if (exception instanceof WebApplicationException) {
            return ((WebApplicationException) exception).getResponse();
        }

        // Log full detail server-side only
        LOGGER.log(Level.SEVERE, "Unhandled exception: " + exception.getMessage(), exception);

        // Return safe generic 500 to client
        return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                .type(MediaType.APPLICATION_JSON)
                .entity(Map.of(
                    "error", "500 Internal Server Error",
                    "message", "An unexpected error occurred on the server. Please contact the administrator."
                ))
                .build();
    }
}
