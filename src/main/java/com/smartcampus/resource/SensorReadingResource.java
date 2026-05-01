package com.smartcampus.resource;

import com.smartcampus.application.DataStore;
import com.smartcampus.exception.SensorUnavailableException;
import com.smartcampus.model.Sensor;
import com.smartcampus.model.SensorReading;

import javax.ws.rs.*;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Part 4 - Sub-Resource for sensor readings.
 *
 * This class is NOT annotated with @Path at the class level.
 * It is "located" by SensorResource.getReadingResource() when a request
 * targets /api/v1/sensors/{sensorId}/readings.
 *
 * Benefit of this pattern: complexity is separated into focused classes
 * rather than one massive controller. Each class has a single responsibility.
 */
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class SensorReadingResource {

    private final Sensor sensor;

    public SensorReadingResource(Sensor sensor) {
        this.sensor = sensor;
    }

    // -------------------------------------------------------------------------
    // GET /api/v1/sensors/{sensorId}/readings  ->  Get all historical readings
    // -------------------------------------------------------------------------
    @GET
    public Response getReadings() {
        List<SensorReading> history = DataStore.readings.getOrDefault(sensor.getId(), new ArrayList<>());
        return Response.ok(history).build();
    }

    // -------------------------------------------------------------------------
    // POST /api/v1/sensors/{sensorId}/readings  ->  Append a new reading
    // Side effect: updates the sensor's currentValue for data consistency.
    // -------------------------------------------------------------------------
    @POST
    public Response addReading(SensorReading reading) {
        // Part 5.3 - Sensors in MAINTENANCE status cannot accept new readings
        if ("MAINTENANCE".equalsIgnoreCase(sensor.getStatus())) {
            throw new SensorUnavailableException(
                "Sensor '" + sensor.getId() + "' is currently under MAINTENANCE and cannot accept readings."
            );
        }
        if ("OFFLINE".equalsIgnoreCase(sensor.getStatus())) {
            throw new SensorUnavailableException(
                "Sensor '" + sensor.getId() + "' is OFFLINE and cannot accept readings."
            );
        }

        if (reading == null) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(Map.of("error", "Reading body is required."))
                    .build();
        }

        // Ensure the reading has a timestamp and UUID
        SensorReading newReading = new SensorReading(reading.getValue());

        // Store the reading
        DataStore.readings.computeIfAbsent(sensor.getId(), k -> new ArrayList<>()).add(newReading);

        // Side effect: update the parent sensor's currentValue
        sensor.setCurrentValue(newReading.getValue());

        return Response.status(Response.Status.CREATED)
                .entity(Map.of(
                    "message", "Reading recorded successfully.",
                    "reading", newReading,
                    "updatedSensorValue", sensor.getCurrentValue()
                ))
                .build();
    }
}
