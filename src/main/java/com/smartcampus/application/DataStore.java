package com.smartcampus.application;

import com.smartcampus.model.Room;
import com.smartcampus.model.Sensor;
import com.smartcampus.model.SensorReading;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Central in-memory data store using static maps.
 *
 * Because JAX-RS creates a new resource instance per request, instance
 * fields would be wiped every request. Using static fields here means
 * all resource instances share the same underlying data — simulating a
 * database without actually using one.
 *
 * In a real app you would use a database or a dependency-injected singleton.
 * For thread safety in production you'd use ConcurrentHashMap, but for
 * this coursework LinkedHashMap (preserving insertion order) is sufficient.
 */
public class DataStore {

    // Rooms keyed by room ID
    public static final Map<String, Room> rooms = new LinkedHashMap<>();

    // Sensors keyed by sensor ID
    public static final Map<String, Sensor> sensors = new LinkedHashMap<>();

    // Readings keyed by sensor ID -> list of readings
    public static final Map<String, List<SensorReading>> readings = new LinkedHashMap<>();

    // Seed some sample data so the API isn't empty on first run
    static {
        Room r1 = new Room("LIB-301", "Library Quiet Study", 50);
        Room r2 = new Room("LAB-101", "Computer Science Lab", 30);
        rooms.put(r1.getId(), r1);
        rooms.put(r2.getId(), r2);

        Sensor s1 = new Sensor("TEMP-001", "Temperature", "ACTIVE", 22.5, "LIB-301");
        Sensor s2 = new Sensor("CO2-001", "CO2", "ACTIVE", 400.0, "LAB-101");
        Sensor s3 = new Sensor("OCC-001", "Occupancy", "MAINTENANCE", 0.0, "LIB-301");
        sensors.put(s1.getId(), s1);
        sensors.put(s2.getId(), s2);
        sensors.put(s3.getId(), s3);

        r1.getSensorIds().add("TEMP-001");
        r1.getSensorIds().add("OCC-001");
        r2.getSensorIds().add("CO2-001");

        readings.put("TEMP-001", new ArrayList<>());
        readings.put("CO2-001", new ArrayList<>());
        readings.put("OCC-001", new ArrayList<>());
    }

    private DataStore() { /* utility class */ }
}
