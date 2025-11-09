# Airport Service

Spring Boot microservice that retrieves airport information from the public [AviationAPI](https://aviationapi.com/) and exposes a clean REST endpoint (`GET /api/v1/airports/{icao}`).

---

## 1. Stack & Requirements
- Java 17
- Maven Wrapper (`./mvnw`)
- Docker (required for the integration test and for packaging the app)

---

## 2. Running the Service

### Option A – Maven (fast feedback)
```bash
# compile, run all tests, build JAR
./mvnw clean verify

# start the service on http://localhost:8080
./mvnw spring-boot:run
```

Sample request:
```bash
curl http://localhost:8080/api/v1/airports/KJFK | jq
```

### Option B – Docker (runtime parity)
```bash
docker build -t airport-service .
docker run --rm -p 8080:8080 airport-service
```

**Why not Docker for every local run?** Maven gives faster iteration while developing/debugging. Docker is still supported for packaging and parity testing, and Testcontainers automatically uses your Docker daemon during `./mvnw test`.

---

## 3. Testing
```bash
./mvnw test
```

- Unit tests cover parsing, service orchestration, controller behaviour, and the health indicator.
- `AirportServiceIntegrationTest` starts a MockServer container (Docker must be running) to validate the full HTTP → provider flow.

Future observability hardening (see Improvements) will add dedicated tests for log/metric emission.

---

## 4. Configuration
Key properties live in `src/main/resources/application.yml`:

| Property | Purpose |
| --- | --- |
| `aviation.provider.base-url` | Upstream endpoint (default `https://api.aviationapi.com/v1`). Override for mocks/alternate providers. |
| `aviation.provider.resilience.*` | Retry, circuit breaker, and timeout settings (Resilience4j). |
| `logging.*`, `management.*` | Structured logging pattern, actuator exposure. |

Override anything via environment variables:
```bash
AVIATION_PROVIDER_BASE_URL=https://mock/api ./mvnw spring-boot:run
```

---

## 5. Architecture, Trade-offs & Thought Process
- **Scalability & load readiness**: the API/service layers are stateless and guarded by resilience policies, making the service easy to scale horizontally behind a load balancer while preventing upstream issues from cascading.
- **Clean layering**: Controller → Service → `AirportDataProvider` port → Aviation API adapter. Keeps the provider swap-friendly and unit tests focused.
- **Resilience first**: retry → circuit breaker → time limiter protect the outbound call. Chosen for simplicity and strong Spring Boot integration; avoids heavier stacks like Hystrix.
- **Observability**: Micrometer timers/counters, structured Logback logs, circuit-breaker-backed health indicator, and CloudWatch-style events (log stub today, AWS SDK drop-in later).
- **Error handling**: Standard `ApiErrorResponse` envelope with explicit error codes (400 validation, 404 not found, 503 upstream, 500 fallback).
- **Extensibility & patterns**: the current structure naturally supports adapter/facade/decorator patterns (e.g., add caching or multiple providers without touching controllers).
- **Data assumptions**: aviation data is relatively static; no cache yet so behaviour stays transparent. A cache decorator or datastore can be introduced once needed.
- **Running locally**: Maven is the default loop for speed. Docker packaging exists for deployment/parity; Testcontainers ensures integration tests still exercise a real container.

---

## 6. Improvements & Next Steps
- **Observability validation**  
  - Add a unit test where the provider mock fails, then assert the health indicator reports `DOWN` and the expected meter/log entry is produced (use `SimpleMeterRegistry` + Logback `ListAppender`).  
  - Extend integration tests to push metrics/logs into a dedicated sink (e.g., `InMemoryMeterRegistry`, `ListAppender`) and assert on them end to end.
- **Provider resilience**: Support multiple providers with a priority/fallback strategy.
- **Caching**: Introduce a short-lived cache (`@Cacheable`/Caffeine) once access patterns are known.
- **Auth & secrets**: Wire API keys or Vault integration if a secured provider replaces AviationAPI.
- **Docs/monitoring**: Provide OpenAPI docs and ready-to-use dashboards when promoting to production.
- **Test coverage**: add assertions around log/metric emission (log appenders + `SimpleMeterRegistry`) to guard regressions.
- **Profilers/benchmarks**: integrate Java Flight Recorder/async-profiler or microbenchmarks to spot hot paths under load.

---

## 7. AI-Assisted Work
Overall design (requirements interpretation, architecture choices, trade-offs) originated from the author. Portions of the implementation were drafted with AI tooling and then manually reviewed, adjusted, and verified through the automated test suite and manually tested.

---

## 8. Reference Commands
- `./mvnw clean verify` – build + full test run (requires Docker for integration test).
- `./mvnw spring-boot:run` – run locally.
- `docker build -t airport-service .` – build container image.
- `curl http://localhost:8080/actuator/health` – check health (includes circuit-breaker state).

---

