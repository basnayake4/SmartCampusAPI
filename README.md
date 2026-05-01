# Smart Campus Sensor & Room Management API

A RESTful API built with **JAX-RS (Jersey 2)** for managing campus rooms and IoT sensors.  
Module: 5COSC022W Client-Server Architectures | University of Westminster

---

## API Overview

This API provides a versioned REST interface at `/api/v1` for:
- Managing **Rooms** (create, list, retrieve, delete with safety constraints)
- Managing **Sensors** (register, list with filtering, link to rooms)
- Recording **Sensor Readings** with historical logging via sub-resources
- Comprehensive **error handling** via custom Exception Mappers
- **Request/Response logging** via JAX-RS filters

### Resource Hierarchy

```
/api/v1
├── /                         → Discovery / HATEOAS metadata
├── /rooms                    → Room collection
│   └── /{roomId}             → Individual room
└── /sensors                  → Sensor collection
    └── /{sensorId}
        └── /readings          → Sub-resource: historical readings
```

---

## Technology Stack

| Layer | Technology |
|---|---|
| Language | Java 11 |
| Framework | JAX-RS 2.1 (Jersey 2.39.1) |
| JSON | Jackson (via jersey-media-json-jackson) |
| Build | Apache Maven |
| Server | Apache Tomcat 9 (or any Servlet 3.1 container) |
| Data | In-memory HashMaps (no database) |

> **Note:** Spring Boot is NOT used. Only JAX-RS as required by the coursework specification.

---

## Build & Run Instructions (NetBeans)

### Prerequisites
- JDK 11 or higher
- Apache Maven 3.6+
- Apache Tomcat 9.x (add to NetBeans via Services > Servers)
- NetBeans IDE 12+

### Steps

1. **Clone the repository**
   ```bash
   git clone https://github.com/YOUR_USERNAME/SmartCampusAPI.git
   cd SmartCampusAPI
   ```

2. **Open in NetBeans**
   - File → Open Project → Select the `SmartCampusAPI` folder
   - NetBeans will detect it as a Maven Web Application

3. **Build the project**
   ```bash
   mvn clean package
   ```
   Or in NetBeans: Right-click project → Clean and Build

4. **Deploy to Tomcat**
   - Right-click project → Properties → Run → Select your Tomcat server
   - Right-click project → Run
   - NetBeans will deploy the WAR and open the browser

5. **Verify the server is running**
   ```bash
   curl http://localhost:8080/SmartCampusAPI/api/v1
   ```

The API base URL is: `http://localhost:8080/SmartCampusAPI/api/v1`

---

## Sample curl Commands

### 1. Discovery endpoint — GET /api/v1
```bash
curl -X GET http://localhost:8080/SmartCampusAPI/api/v1 \
  -H "Accept: application/json"
```

### 2. Get all rooms — GET /api/v1/rooms
```bash
curl -X GET http://localhost:8080/SmartCampusAPI/api/v1/rooms \
  -H "Accept: application/json"
```

### 3. Create a new room — POST /api/v1/rooms
```bash
curl -X POST http://localhost:8080/SmartCampusAPI/api/v1/rooms \
  -H "Content-Type: application/json" \
  -d '{"id":"ENG-205","name":"Engineering Workshop","capacity":40}'
```

### 4. Register a new sensor — POST /api/v1/sensors
```bash
curl -X POST http://localhost:8080/SmartCampusAPI/api/v1/sensors \
  -H "Content-Type: application/json" \
  -d '{"id":"TEMP-099","type":"Temperature","status":"ACTIVE","currentValue":0.0,"roomId":"ENG-205"}'
```

### 5. Filter sensors by type — GET /api/v1/sensors?type=CO2
```bash
curl -X GET "http://localhost:8080/SmartCampusAPI/api/v1/sensors?type=CO2" \
  -H "Accept: application/json"
```

### 6. Post a sensor reading — POST /api/v1/sensors/{sensorId}/readings
```bash
curl -X POST http://localhost:8080/SmartCampusAPI/api/v1/sensors/TEMP-001/readings \
  -H "Content-Type: application/json" \
  -d '{"value":24.7}'
```

### 7. Get all readings for a sensor — GET /api/v1/sensors/{sensorId}/readings
```bash
curl -X GET http://localhost:8080/SmartCampusAPI/api/v1/sensors/TEMP-001/readings \
  -H "Accept: application/json"
```

### 8. Delete a room with sensors (expect 409) — DELETE /api/v1/rooms/{roomId}
```bash
curl -X DELETE http://localhost:8080/SmartCampusAPI/api/v1/rooms/LIB-301
```

### 9. Post reading to MAINTENANCE sensor (expect 403)
```bash
curl -X POST http://localhost:8080/SmartCampusAPI/api/v1/sensors/OCC-001/readings \
  -H "Content-Type: application/json" \
  -d '{"value":15.0}'
```

### 10. Register sensor with invalid roomId (expect 422)
```bash
curl -X POST http://localhost:8080/SmartCampusAPI/api/v1/sensors \
  -H "Content-Type: application/json" \
  -d '{"id":"FAKE-001","type":"CO2","status":"ACTIVE","currentValue":0.0,"roomId":"DOES-NOT-EXIST"}'
```

---

## Conceptual Report — Question Answers

---

### Part 1.1 — JAX-RS Resource Lifecycle

By default, JAX-RS creates a **new instance of each Resource class for every incoming HTTP request** (request-scoped, per-request instantiation). The runtime does NOT treat resource classes as singletons unless explicitly annotated with `@Singleton`.

**Impact on in-memory data management:**  
Because each request gets a fresh resource instance, any data stored as instance fields (e.g., `private Map<String,Room> rooms = new HashMap<>()`) would be initialised fresh with every request — all previously stored data would be lost.

To prevent this, this project uses a dedicated `DataStore` class with **static fields**. Static fields belong to the class itself rather than any instance, so all resource instances created across all requests share the same underlying maps. This is thread-safe enough for a single-threaded development/demo context; in production, `ConcurrentHashMap` would be used to guard against race conditions when multiple requests modify the data simultaneously.

---

### Part 1.2 — HATEOAS

**Hypermedia as the Engine of Application State (HATEOAS)** means that API responses include links to related resources and available actions, rather than just data. The client navigates the API by following these embedded links — similar to how a web browser follows hyperlinks without needing to know every URL in advance.

**Benefits over static documentation:**
- **Self-discoverability:** A client hitting `/api/v1` immediately learns what resources exist (`/rooms`, `/sensors`) without reading external docs.
- **Reduced coupling:** If resource URLs change, the server updates its links — clients following links programmatically adapt automatically rather than breaking.
- **Guided workflow:** Responses can include only the actions that are *currently valid* (e.g., a room with sensors shows a `"remove_sensors"` link but not a `"delete"` link), preventing invalid state transitions.

---

### Part 2.1 — IDs vs Full Objects in List Responses

| Approach | Pros | Cons |
|---|---|---|
| Return only IDs | Tiny payload, fast network transfer | Client must make N additional requests to get details (N+1 problem) |
| Return full objects | Single request gets all data, client can render immediately | Larger payload, more bandwidth, slower if list is huge |

For the Smart Campus API, returning **full objects** in list responses is preferred because campus managers typically need to see room names and capacities immediately — not just IDs. For very large datasets, pagination would be added.

---

### Part 2.2 — Idempotency of DELETE

**Yes, the DELETE operation is idempotent in this implementation.**

Idempotency means that making the same request multiple times produces the same server state as making it once. If a client sends `DELETE /api/v1/rooms/ENG-205`:
- **First call:** The room exists, has no sensors, is removed — returns `200 OK`.
- **Second call:** The room no longer exists. Instead of throwing a 404 error, the API returns `200 OK` with a message indicating the room was already gone.

This matches the HTTP specification's intent for DELETE: the desired end state (room does not exist) is achieved regardless of how many times the request is sent. This is important for reliability — if a network timeout causes a client to retry a DELETE, it should not receive an unexpected error.

---

### Part 3.1 — @Consumes and Content-Type Mismatch

The `@Consumes(MediaType.APPLICATION_JSON)` annotation declares that the POST endpoint **only accepts** requests with a `Content-Type: application/json` header.

If a client sends data with a different content type (e.g., `text/plain` or `application/xml`):
- JAX-RS inspects the incoming `Content-Type` header before invoking the method.
- Since no method is annotated to handle `text/plain`, the runtime returns **HTTP 415 Unsupported Media Type** automatically.
- The resource method body is never executed — the rejection happens at the framework level, before any business logic runs.

This protects the API from malformed data and ensures the JSON deserialiser is only invoked when the content type is correct.

---

### Part 3.2 — @QueryParam vs Path Segment for Filtering

| Design | Example | Best for |
|---|---|---|
| Query parameter | `/api/v1/sensors?type=CO2` | Filtering, searching, optional refinement |
| Path segment | `/api/v1/sensors/type/CO2` | Identifying a distinct resource |

**Why query parameters are superior for filtering:**

1. **Optionality:** Query params are naturally optional. `/api/v1/sensors` returns all sensors; adding `?type=CO2` narrows the result. A path segment approach requires a separate route definition for the filtered and unfiltered cases.
2. **Semantic correctness:** REST paths should identify *resources*, not operations or filter criteria. `/api/v1/sensors/type/CO2` implies `type/CO2` is itself a resource, which is misleading.
3. **Composability:** Multiple filters combine naturally: `?type=CO2&status=ACTIVE`. Path-based filters do not compose cleanly.
4. **Caching:** Query parameters allow caches to key on the full URL including params, while path-based filters can sometimes confuse proxy caches.

---

### Part 4.1 — Sub-Resource Locator Pattern

The Sub-Resource Locator pattern uses a method that **returns an object** (rather than a response) when a path segment is matched. JAX-RS then inspects the returned object's annotations to handle the rest of the path.

**Architectural benefits:**

- **Separation of concerns:** `SensorResource` handles sensor-level operations. `SensorReadingResource` handles reading-level operations. Each class has a single, clear responsibility.
- **Reduced complexity:** A single "mega-controller" handling `/sensors`, `/sensors/{id}`, `/sensors/{id}/readings`, and `/sensors/{id}/readings/{rid}` would grow to hundreds of lines. Sub-resources keep classes small and testable.
- **Context injection:** The locator method receives `@PathParam` values and can pass contextual data (the parent `Sensor` object) to the sub-resource constructor, so the sub-resource always has the right context without repeating lookups.
- **Reusability:** The same sub-resource class could theoretically be reused by multiple parent resources if the design required it.

---

### Part 5.2 — Why 422 Over 404 for Missing roomId Reference

- **404 Not Found** means the *requested URI* could not be found on the server. The URI `/api/v1/sensors` is perfectly valid and was found — so 404 would be misleading.
- **422 Unprocessable Entity** means the server understood the request format (valid JSON, correct content type) but the **semantic content** is invalid — in this case, the `roomId` field references an entity that doesn't exist.

422 communicates the exact nature of the problem: "your JSON was parseable, but its data is logically inconsistent with the current server state." This is far more helpful to API consumers debugging their integration than a generic 404.

---

### Part 5.4 — Security Risks of Exposing Stack Traces

Exposing raw Java stack traces to external API consumers creates several serious security risks:

1. **Technology fingerprinting:** Stack traces reveal the exact framework (Jersey, Tomcat), Java version, and library versions in use. Attackers can cross-reference these against public CVE databases to find known, unpatched vulnerabilities.
2. **Internal path disclosure:** File paths and package names (e.g., `com.smartcampus.resource.SensorResource.java:87`) reveal the internal code structure, making it easier to reason about the application's logic.
3. **Business logic exposure:** Exception messages often include internal variable names, SQL fragments, or configuration values that should never be client-visible.
4. **Targeted injection attacks:** Knowing the exact line and method that failed helps an attacker craft inputs to repeatedly trigger that failure path in a targeted way.

The correct approach (implemented here via `GlobalExceptionMapper`) is to log the full trace server-side for developers, while returning only a generic, opaque error message to the client.

---

### Part 5.5 — Filters vs Manual Logging

Using JAX-RS filters for cross-cutting concerns like logging is superior to inserting `Logger.info()` into every resource method for several reasons:

- **DRY principle:** One filter class handles all endpoints. Adding a new endpoint automatically benefits from logging with zero extra code.
- **Consistency:** Manual logging risks developers forgetting to add it, or using different formats across methods — filters guarantee uniform log output.
- **Separation of concerns:** Resource methods should contain only business logic. Logging, authentication, CORS headers, and compression are infrastructure concerns that belong in the filter pipeline.
- **Maintainability:** Changing the log format, adding a correlation ID, or switching logging libraries requires editing one file — not dozens of resource methods.
- **Framework alignment:** JAX-RS was explicitly designed with filters as the mechanism for cross-cutting concerns, making this the idiomatic and expected approach.
