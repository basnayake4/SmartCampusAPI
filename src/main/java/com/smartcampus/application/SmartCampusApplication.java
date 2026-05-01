package com.smartcampus.application;

import com.smartcampus.filter.LoggingFilter;
import com.smartcampus.exception.*;
import com.smartcampus.resource.DiscoveryResource;
import com.smartcampus.resource.RoomResource;
import com.smartcampus.resource.SensorResource;
import com.smartcampus.resource.TestResource;

import javax.ws.rs.ApplicationPath;
import javax.ws.rs.core.Application;
import java.util.HashSet;
import java.util.Set;

/**
 * JAX-RS Application entry point.
 *
 * Lifecycle note (for report):
 * By default, JAX-RS creates a NEW instance of each Resource class per
 * HTTP request (request-scoped). This means resource classes are NOT
 * singletons. As a result, any in-memory data stored as instance fields
 * would be lost after each request. To share state (our HashMaps), we
 * use a separate singleton DataStore class that holds static maps — this
 * ensures data persists across requests without needing a database.
 */
@ApplicationPath("/api/v1")
public class SmartCampusApplication extends Application {

    @Override
    public Set<Class<?>> getClasses() {
        Set<Class<?>> classes = new HashSet<>();

        // Resources
        classes.add(DiscoveryResource.class);
        classes.add(RoomResource.class);
        classes.add(SensorResource.class);
        classes.add(TestResource.class);

        // Exception Mappers
        classes.add(RoomNotEmptyExceptionMapper.class);
        classes.add(LinkedResourceNotFoundExceptionMapper.class);
        classes.add(SensorUnavailableExceptionMapper.class);
        classes.add(GlobalExceptionMapper.class);

        // Filters
        classes.add(LoggingFilter.class);

        return classes;
    }
}
