package com.smartcampus.filter;

import javax.ws.rs.container.ContainerRequestContext;
import javax.ws.rs.container.ContainerRequestFilter;
import javax.ws.rs.container.ContainerResponseContext;
import javax.ws.rs.container.ContainerResponseFilter;
import javax.ws.rs.ext.Provider;
import java.io.IOException;
import java.util.logging.Logger;

/**
 * Part 5.5 - API Request & Response Logging Filter.
 *
 * Implements BOTH ContainerRequestFilter and ContainerResponseFilter
 * in one class so every request/response pair is logged automatically.
 *
 * Why filters over manual Logger.info() in every method?
 * - Single point of maintenance: change logging format in one place.
 * - No risk of forgetting to log in a new endpoint.
 * - Keeps resource classes focused on business logic (separation of concerns).
 * - Filters are a standard JAX-RS cross-cutting mechanism — same approach
 *   used for authentication, CORS, compression, etc.
 */
@Provider
public class LoggingFilter implements ContainerRequestFilter, ContainerResponseFilter {

    private static final Logger LOGGER = Logger.getLogger(LoggingFilter.class.getName());

    @Override
    public void filter(ContainerRequestContext requestContext) throws IOException {
        LOGGER.info(String.format(
            "[REQUEST]  Method: %-7s | URI: %s",
            requestContext.getMethod(),
            requestContext.getUriInfo().getRequestUri()
        ));
    }

    @Override
    public void filter(ContainerRequestContext requestContext,
                       ContainerResponseContext responseContext) throws IOException {
        LOGGER.info(String.format(
            "[RESPONSE] Method: %-7s | URI: %s | Status: %d %s",
            requestContext.getMethod(),
            requestContext.getUriInfo().getRequestUri(),
            responseContext.getStatus(),
            responseContext.getStatusInfo().getReasonPhrase()
        ));
    }
}
