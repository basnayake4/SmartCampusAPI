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
| Server | Apache Tomcat 9 (Servlet 3.1 container) |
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
   git clone https://github.com/basnayake4/SmartCampusAPI.git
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

5. **Verify the server is running**
   ```bash
   curl http://localhost:8080/SmartCampusAPI/api/v1
   ```

The API base URL is: `http://localhost:8080/SmartCampusAPI/api/v1`

---

## Sample curl Commands

### 1. Discovery endpoint
```bash
curl -X GET http://localhost:8080/SmartCampusAPI/api/v1 \
  -H "Accept: application/json"
```

### 2. Get all rooms
```bash
curl -X GET http://localhost:8080/SmartCampusAPI/api/v1/rooms \
  -H "Accept: application/json"
```

### 3. Create a new room
```bash
curl -X POST http://localhost:8080/SmartCampusAPI/api/v1/rooms \
  -H "Content-Type: application/json" \
  -d '{"id":"ENG-205","name":"Engineering Workshop","capacity":40}'
```

### 4. Register a new sensor
```bash
curl -X POST http://localhost:8080/SmartCampusAPI/api/v1/sensors \
  -H "Content-Type: application/json" \
  -d '{"id":"TEMP-099","type":"Temperature","status":"ACTIVE","currentValue":0.0,"roomId":"ENG-205"}'
```

### 5. Filter sensors by type
```bash
curl -X GET "http://localhost:8080/SmartCampusAPI/api/v1/sensors?type=CO2" \
  -H "Accept: application/json"
```

### 6. Post a sensor reading
```bash
curl -X POST http://localhost:8080/SmartCampusAPI/api/v1/sensors/TEMP-001/readings \
  -H "Content-Type: application/json" \
  -d '{"value":24.7}'
```

### 7. Get all readings for a sensor
```bash
curl -X GET http://localhost:8080/SmartCampusAPI/api/v1/sensors/TEMP-001/readings \
  -H "Accept: application/json"
```

### 8. Delete a room with sensors (expect 409)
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

## Report — Question Answers

---

### Part 1.1 — JAX-RS Resource Class Lifecycle

By default, the JAX-RS specification mandates that a new instance of each resource class is instantiated for every incoming HTTP request. This is known as the **per-request lifecycle**. The runtime does not treat resource classes as singletons unless the developer explicitly applies the `@Singleton` annotation or registers the class as a singleton within the application configuration.

This architectural decision has a direct and significant consequence for the management of in-memory data structures. Because a fresh instance is created per request, any state stored as an instance field — such as `private Map<String, Room> rooms = new HashMap<>()` — would be re-initialised to an empty collection on every request, resulting in complete data loss between calls.

To address this, the present implementation delegates all persistent state to a dedicated `DataStore` class that declares its maps as `static` fields. Static fields belong to the class loader rather than any individual object instance; consequently, all resource instances created across all requests share the same underlying data structures. This effectively simulates a shared in-memory database without requiring an external persistence layer. In a production-grade system, `ConcurrentHashMap` would be employed in place of a standard HashMap to provide thread safety and prevent race conditions under concurrent load.

---

### Part 1.2 — Hypermedia and HATEOAS

Hypermedia as the Engine of Application State (HATEOAS) is a constraint of the REST architectural style in which every API response includes not only the requested data but also a set of contextually relevant hyperlinks that describe the available next actions or related resources. This approach mirrors the navigational model of the World Wide Web, where a client need not possess prior knowledge of all URLs — it simply follows the links embedded in each response.

**Advantages over static documentation include:**

1. **Self-discoverability:** A developer or automated client can begin at the root endpoint (`/api/v1`) and discover all available resources — rooms, sensors — without consulting any external documentation.
2. **Reduced client-server coupling:** Should resource URIs change in a future API version, clients that navigate by following embedded links will adapt automatically, whereas clients hard-coding static URIs will break.
3. **Guided workflows:** The server can embed only those links that are valid for the current resource state. For example, a room that still contains sensors could omit a delete link, thereby preventing invalid client operations before they are attempted.
4. **Evolvability:** New capabilities can be introduced by adding links to existing responses, enabling progressive enhancement without breaking backwards compatibility.

---

### Part 2.1 — Implications of Returning IDs Versus Full Objects

The choice between returning only resource identifiers or complete resource representations in a collection response involves a fundamental trade-off between network efficiency and client-side processing burden:

| Approach | Advantages | Disadvantages |
|---|---|---|
| Return IDs only | Minimal payload size; reduced bandwidth consumption; faster initial response time. | Client must issue N additional GET requests to retrieve details — the N+1 query problem — significantly increasing total latency and server load. |
| Return full objects | Single round-trip retrieves all necessary data; client can render the interface immediately without additional requests. | Larger response payload; greater bandwidth consumption; potentially slower if the collection is large and not all fields are required. |

For the Smart Campus API, returning full room objects in list responses is the preferred approach, as facilities managers require immediate visibility of room names, capacities, and assigned sensor counts. For very large datasets, this strategy would be complemented by server-side pagination.

---

### Part 2.2 — Idempotency of the DELETE Operation

The DELETE operation is **idempotent** in this implementation. Idempotency is defined as the property whereby applying an operation multiple times produces the same observable server state as applying it once. For the room deletion endpoint, the following behaviour is observed:

- **First invocation:** The room exists and has no sensors assigned; it is successfully removed from the data store and the service returns HTTP 200 OK.
- **Subsequent invocations:** The room no longer exists in the data store. Rather than returning HTTP 404 Not Found — which would imply an error state — the service returns HTTP 200 OK with a message confirming that the room does not exist or has already been removed.

This design is consistent with the HTTP specification's guidance on idempotency: the intended end state (the room is absent) is achieved regardless of how many times the request is issued. This is particularly valuable in distributed systems where network timeouts may cause clients to retry requests; an idempotent DELETE ensures that retries do not produce unexpected error responses.

---

### Part 3.1 — Consequences of a Content-Type Mismatch with @Consumes

The `@Consumes(MediaType.APPLICATION_JSON)` annotation explicitly declares that the POST endpoint will only process requests whose `Content-Type` header is set to `application/json`. This constraint is enforced by the JAX-RS runtime during the request matching phase, prior to the invocation of any resource method.

If a client submits a request with an incompatible content type, such as `text/plain` or `application/xml`, the JAX-RS runtime will determine that no resource method is capable of consuming the supplied media type and will automatically return an **HTTP 415 Unsupported Media Type** response. Crucially, the resource method body is never executed, meaning no business logic runs and no partial state changes occur. This behaviour provides a robust first line of defence against malformed or incorrectly formatted requests, ensuring that the JSON deserialiser is only invoked when the content type guarantee is satisfied.

---

### Part 3.2 — Query Parameters vs Path Segments for Filtering

The query parameter approach (`/api/v1/sensors?type=CO2`) is considered architecturally superior to embedding filter criteria within the URL path (`/api/v1/sensors/type/CO2`) for the following reasons:

1. **Optionality:** Query parameters are inherently optional. The endpoint `/api/v1/sensors` returns all sensors by default; appending `?type=CO2` refines the result set. A path-based design would require separate route definitions to handle both the filtered and unfiltered cases.
2. **Semantic correctness:** REST URI paths are intended to identify resources, not to encode operational parameters. The path segment `/type/CO2` implies that `type/CO2` is itself a discrete resource, which is semantically misleading.
3. **Composability:** Multiple filtering criteria compose naturally as query parameters (`?type=CO2&status=ACTIVE`), whereas path-based filters do not extend cleanly to multi-criteria scenarios.
4. **Cacheability:** HTTP caches and reverse proxies use the full request URI as the cache key. Query parameters are part of the URI and are correctly handled by standard caching infrastructure, whereas unconventional path structures may produce unexpected caching behaviour.

---

### Part 4.1 — Architectural Benefits of the Sub-Resource Locator Pattern

The Sub-Resource Locator pattern is a JAX-RS mechanism in which a resource method returns an object instance rather than a Response. The JAX-RS runtime then inspects the annotations of that returned object to continue dispatching the request to the appropriate handler. This pattern provides several significant architectural advantages over consolidating all nested path handling within a single monolithic controller class:

1. **Separation of concerns:** Each class is responsible for a single, well-defined domain. `SensorResource` manages sensor-level operations, while `SensorReadingResource` exclusively handles reading history. This adheres to the Single Responsibility Principle and produces code that is substantially easier to understand, test, and maintain.
2. **Reduction of complexity:** A single controller managing the full hierarchy of `/sensors`, `/sensors/{id}`, `/sensors/{id}/readings`, and `/sensors/{id}/readings/{rid}` would accumulate hundreds of lines of code. Sub-resource delegation keeps each class focused and concise.
3. **Contextual data injection:** The locator method can extract path parameters and pass them as constructor arguments to the sub-resource. In this implementation, the parent `Sensor` object is resolved once and passed to `SensorReadingResource`, eliminating redundant data store lookups in every sub-resource method.
4. **Reusability:** A sub-resource class is a plain Java object and can, in principle, be reused by multiple parent resources if future requirements demand it, without duplicating endpoint logic.

---

### Part 5.2 — Semantic Accuracy of HTTP 422 Over HTTP 404

When a client submits a POST request to register a new sensor with a `roomId` that does not correspond to any existing room, the appropriate HTTP status code is **422 Unprocessable Entity** rather than **404 Not Found**. The distinction is semantic and important:

- **HTTP 404 Not Found** signifies that the target resource identified by the request URI could not be located on the server. In this scenario, the URI `/api/v1/sensors` is perfectly valid and was successfully resolved; returning 404 would therefore be factually incorrect and misleading to the client.
- **HTTP 422 Unprocessable Entity** communicates that the server successfully received and parsed the request — the JSON was syntactically valid and the content type was correct — but was unable to process it because the semantic content is logically inconsistent with the current application state. Specifically, the `roomId` field within the payload references a dependency that does not exist.

Using 422 provides the client with a precise diagnostic signal: the request structure was correct, but its referenced data was not. This is considerably more actionable than a generic 404, particularly for developers integrating with the API.

---

### Part 5.4 — Cybersecurity Risks of Exposing Stack Traces

Returning raw Java stack traces in API error responses constitutes a significant information disclosure vulnerability. The following risks arise from this practice:

1. **Technology and version fingerprinting:** Stack traces expose the precise names and versions of frameworks, libraries, and the JVM in use (e.g., Jersey 2.39.1, Tomcat 9.0.x, Java 11). An attacker can cross-reference these against public vulnerability databases (CVE, NVD) to identify known, unpatched exploits applicable to the target system.
2. **Internal path and package disclosure:** Fully qualified class names and file paths (e.g., `com.smartcampus.resource.SensorResource.java:87`) reveal the internal package structure and source code organisation, reducing the effort required for targeted attacks.
3. **Business logic exposure:** Exception messages frequently contain internal variable values, configuration parameters, or fragments of query logic that were never intended to be client-visible, potentially leaking sensitive operational details.
4. **Targeted exploit crafting:** Knowledge of the exact class, method, and line number at which an exception occurred enables an attacker to craft highly specific inputs designed to repeatedly trigger that failure path, facilitating denial-of-service or further exploitation attempts.

The correct mitigation, implemented in this project via the `GlobalExceptionMapper`, is to log the complete stack trace server-side — where it is accessible only to authorised developers — while returning a minimal, opaque HTTP 500 response to the client that discloses no internal implementation details.

---

### Part 5.5 — JAX-RS Filters vs Manual Logging Statements

Implementing logging as a JAX-RS filter — by creating a class that implements both `ContainerRequestFilter` and `ContainerResponseFilter` — is architecturally preferable to manually inserting `Logger.info()` calls within individual resource methods for the following reasons:

1. **Adherence to the DRY principle:** A single filter class intercepts every request and response in the application. Any newly added endpoint is automatically covered, with no additional logging code required.
2. **Guaranteed consistency:** Manual logging is prone to omission — a developer may forget to add a log statement in a new method, or may use a different format. Filters guarantee uniform, consistent log output across the entire API surface.
3. **Separation of concerns:** Resource methods should encapsulate business logic exclusively. Cross-cutting concerns such as logging, authentication, CORS header injection, and request compression are infrastructure responsibilities that properly belong in the filter pipeline, keeping resource classes clean and focused.
4. **Maintainability:** Modifying the log format, enriching log entries with correlation identifiers, or migrating to a different logging framework requires changes to a single filter class rather than modifications scattered across dozens of resource methods.
5. **Framework alignment:** The JAX-RS specification was explicitly designed with the filter and interceptor chain as the designated mechanism for cross-cutting concerns. Leveraging this mechanism produces idiomatic, industry-standard code that other developers will recognise and maintain with confidence.
MDEOF
echo "Done"
Output

Done
Done
