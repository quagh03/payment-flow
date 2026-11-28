# SPEC-00 detailed design — platform skeleton

Design for the accepted [SPEC-00](../../specs/00-platform-skeleton.md). The work is broken into [features and user stories](README.md). It applies the platform baseline and the common-module section of the [architecture](../../architecture/overview.md), plus [ADR 0001](../../adr/0001-java-25-spring-boot-4.md), [ADR 0004](../../adr/0004-correlation-scoped-value.md), [ADR 0005](../../adr/0005-common-modules.md), [ADR 0006](../../adr/0006-api-envelope.md), [ADR 0013](../../adr/0013-maven.md), [ADR 0015](../../adr/0015-no-discovery-or-config-server.md), and [ADR 0016](../../adr/0016-local-open-tools.md).

Versions below are the ones current on 2026-11-28. The parent POM owns them. Patch bumps later are a parent-POM change, not a change scattered through modules.

| Piece | Version |
|-------|---------|
| Java | 25 |
| Spring Boot | 4.2.0 |
| Jackson | 3.1.8, managed by the Boot BOM. Not declared by hand |
| Kafka image | `apache/kafka:4.4.0` |
| PostgreSQL image | `postgres:18` |
| Redis image | `redis:8` |
| RabbitMQ image | `rabbitmq:4-management` |
| Mailpit image | `axllent/mailpit` pinned to the stable tag current on the day this is built |

## 1. What this slice produces

A repository that builds, a Compose file whose five infrastructure processes become healthy, and two libraries:

- `common-core`, plain Java. The envelope, the error code contract, and `BusinessException`.
- `common-web`, a Spring Boot auto-configuration for servlet applications. It renders the envelope, maps exceptions, and binds the correlation id.

There is no service, no gateway, no database migration, and no Docker image of our own. The scenarios are proved by `./mvnw verify`, by Compose health, and by MockMvc tests inside `common-web`.

Left for later specs, on purpose:

| Named in the architecture | Why it is not here |
|---------------------------|--------------------|
| `common-security`, `common-messaging`, `common-contracts`, `common-test` | SPEC-00 out of scope. Each arrives with the spec that first needs it |
| Paging model | No list API exists yet |
| OpenAPI defaults | No service publishes a schema yet |
| Prometheus, Grafana, Tempo, structured JSON logs | SPEC-09 |
| Per-service CI path filters | Deferred in SPEC-00 until a second service exists |
| Virtual threads | A performance experiment in SPEC-09. This slice does not set `spring.threads.virtual.enabled` |

## 2. Repository

```
payment-flow/
├── pom.xml
├── mvnw
├── mvnw.cmd
├── .mvn/wrapper/
├── .gitignore
├── .gitlab-ci.yml
├── common/
│   ├── pom.xml
│   ├── common-core/
│   └── common-web/
├── infra/
│   └── docker-compose.yml
└── docs/
```

Group id `dev.paymentflow`. Artifact versions `0.1.0-SNAPSHOT`. Root packaging `pom`. Base package `dev.paymentflow`.

`.gitignore` ignores `target/`, `.idea/`, `*.iml`, `.DS_Store`, and `infra/.env`. No `services/` directory until SPEC-01.

The Maven wrapper is how CI and a laptop run the same Maven. The acceptance command is `./mvnw verify` from the root. That is the `mvn verify` the spec requires, with the distribution pinned by the wrapper.

## 3. Parent POM

The root POM is the parent. It extends `spring-boot-starter-parent` 4.2.0 so plugin and dependency versions come from Boot, then sets:

```xml
<properties>
  <java.version>25</java.version>
</properties>
```

`java.version` is the only version property this slice adds. The Boot parent turns it into the compiler release. Child modules do not declare versions for anything the BOM manages.

```xml
<modules>
  <module>common</module>
</modules>
```

`common/pom.xml` is an aggregator (`packaging` `pom`) whose modules are `common-core` and `common-web`. A service added later is a new root module. It does not sit under `common`.

`pluginManagement` in the root adds `maven-enforcer-plugin` 3.5.0. Only `common-core` binds it. The Boot parent already manages the compiler and Surefire, and Surefire on this line runs JUnit 6.

No `spring-boot-maven-plugin` anywhere in this slice. Neither common module is a bootable jar.

## 4. common-core

Artifact `common-core`. No Spring dependency, compile or test. The enforcer rule `bannedDependencies` fails the build if `org.springframework` or `org.springframework.boot` appears. That is the acceptance check "it does not depend on Spring", enforced by `./mvnw verify` rather than by inspection.

Test scope is `org.junit.jupiter:junit-jupiter` only. Versions omitted.

### 4.1 Types

```
dev.paymentflow.common.correlation.Correlation
dev.paymentflow.common.api.ApiResponse
dev.paymentflow.common.api.ApiError
dev.paymentflow.common.error.ErrorCode
dev.paymentflow.common.error.CommonErrorCode
dev.paymentflow.common.error.BusinessException
```

`Correlation` holds the id for the whole monorepo, including the gateway later, which uses `common-core` and not `common-web`.

```java
public final class Correlation {
    public static final String HEADER = "X-Correlation-Id";
    public static final String MDC_KEY = "correlationId";
    public static final ScopedValue<String> ID = ScopedValue.newInstance();

    public static String current() {
        return ID.isBound() ? ID.get() : null;
    }
}
```

The id is not a thread local. Logging still reads a thread local, so `common-web` copies `current()` into the MDC under `MDC_KEY` and removes it when the request ends. ADR 0004.

```java
public interface ErrorCode {
    String code();
    int httpStatus();
    String defaultMessage();
}
```

`httpStatus` is an `int` because this module cannot see Spring's `HttpStatus`. `CommonErrorCode` is the only enum here. Service codes (`PAYMENT_…`, `ACCOUNT_…`, `IDENTITY_…`) stay in those services.

| Constant | HTTP | Default message |
|----------|------|-----------------|
| `VALIDATION_FAILED` | 400 | Request is invalid |
| `INTERNAL_ERROR` | 500 | An unexpected error occurred |

`code()` returns `name()`. `SUCCESS` is not an error code.

```java
public record ApiError(String field, String message) {}

public record ApiResponse<T>(
    String code,
    String message,
    T data,
    List<ApiError> errors,
    String correlationId,
    Instant timestamp) {

    public static final String SUCCESS_CODE = "SUCCESS";

    public static <T> ApiResponse<T> ok(T data) { /* SUCCESS, "OK", data, errors=null */ }

    public static ApiResponse<Void> fail(ErrorCode errorCode, List<ApiError> errors) {
        /* errorCode.code(), errorCode.defaultMessage(), data=null, errors */
    }
}
```

Both factories set `correlationId` from `Correlation.current()` and `timestamp` from `Instant.now()` (UTC). `ok` sets `errors` to null so Jackson omits it. `fail` always receives a list, which may be empty, so an error body always contains `errors`. `fail` copies the list.

There is no `ResponseBodyAdvice` that wraps controller return values. A controller that wants the envelope returns `ApiResponse.ok(data)`. The HTTP status is not inside the envelope. Returning the record directly is 200. A later controller that needs 202 returns `ResponseEntity.status(202).body(ApiResponse.ok(data))`.

```java
public class BusinessException extends RuntimeException {
    private final ErrorCode errorCode;
    private final List<ApiError> errors;

    public BusinessException(ErrorCode errorCode) { this(errorCode, List.of()); }

    public BusinessException(ErrorCode errorCode, List<ApiError> errors) {
        super(errorCode.code());
        this.errorCode = errorCode;
        this.errors = List.copyOf(errors);
    }
}
```

It is a `RuntimeException` so a future transaction rolls back when it is thrown. The exception message is the code, for logs. The JSON `message` is `errorCode.defaultMessage()`, and the handler is the only place that chooses it. No constructor takes a free-text client message. A more specific sentence is a new `ErrorCode`.

### 4.2 JSON shape

Nulls are omitted. `Instant` is written as ISO-8601 UTC. Field order follows the record.

Success:

```json
{
  "code": "SUCCESS",
  "message": "OK",
  "data": { "paymentId": "0b9f6c1e" },
  "correlationId": "c1a7e0d4-7e2a-4c1b-9f0a-6d5e4c3b2a19",
  "timestamp": "2026-11-28T02:30:00Z"
}
```

Error:

```json
{
  "code": "VALIDATION_FAILED",
  "message": "Request is invalid",
  "errors": [
    { "field": "amount", "message": "must be greater than 0" }
  ],
  "correlationId": "c1a7e0d4-7e2a-4c1b-9f0a-6d5e4c3b2a19",
  "timestamp": "2026-11-28T02:30:00Z"
}
```

The architecture's short `correlationId` is an abbreviation. The value this slice generates is a UUID string, 36 characters, with hyphens. An error response is never HTTP 200. `data` is absent on errors. `errors` is absent on success.

### 4.3 Unit tests

`ApiResponseTest` in `common-core`:

- `ok` sets `SUCCESS`, `OK`, the data, a null error list, a null correlation id when `Correlation.ID` is unbound, and a non-null timestamp.
- Inside `ScopedValue.where(Correlation.ID, "abc").run(...)`, `ok` copies `abc`.
- `fail(CommonErrorCode.INTERNAL_ERROR, List.of())` sets `INTERNAL_ERROR`, the default message, null data, and an empty error list.

## 5. common-web

Artifact `common-web`. Dependencies, versions omitted:

- `dev.paymentflow:common-core`
- `spring-boot-starter-webmvc`
- `spring-boot-starter-validation`
- test: `spring-boot-starter-webmvc-test`

It is an auto-configuration library. A future service adds the dependency and does not `@Import` it and does not component-scan `dev.paymentflow`.

```
dev.paymentflow.common.web.CommonWebAutoConfiguration
dev.paymentflow.common.web.CorrelationFilter
dev.paymentflow.common.web.ApiExceptionHandler
dev.paymentflow.common.web.WebDefaultsProperties
```

Registration file, one class name, no spring.factories:

`src/main/resources/META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`

```
dev.paymentflow.common.web.CommonWebAutoConfiguration
```

```java
@AutoConfiguration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@ConditionalOnProperty(prefix = "paymentflow.web", name = "enabled", matchIfMissing = true)
public class CommonWebAutoConfiguration {
    // beans below, each @ConditionalOnMissingBean
}
```

`paymentflow.web.enabled=false` switches the module off. A service replaces one bean by declaring its own of the same type.

### 5.1 Correlation filter

`CorrelationFilter` extends `OncePerRequestFilter`, annotated `@Order(Ordered.HIGHEST_PRECEDENCE)`, registered as a `@Bean`. Boot maps a `Filter` bean to all paths. It runs outside later security filters so SPEC-01 inherits the binding.

For each request:

1. Read `X-Correlation-Id`.
2. Use the trimmed value when it is non-blank, at most 128 characters, and contains no ISO control characters. Otherwise generate `UUID.randomUUID().toString()`. A blank header is the spec's "request without an id". A value that would break a log line is treated the same way, and the generated id is what comes back.
3. Set the response header `X-Correlation-Id` to that value before the chain runs. The spec requires the id in the body and the logs. The response header is the same value so a client can read it without parsing the body.
4. `MDC.put(Correlation.MDC_KEY, id)`.
5. `ScopedValue.where(Correlation.ID, id).call(...)` around `chain.doFilter`. `call` is used because `run` cannot throw the checked exceptions from the servlet chain. Unwrap `ServletException` and `IOException` and rethrow them.
6. In a `finally`, `MDC.remove(Correlation.MDC_KEY)`.

The filter does not log the request. It does not read the body.

Default console output does not print MDC keys. An `EnvironmentPostProcessor`, registered in `META-INF/spring/org.springframework.boot.env.EnvironmentPostProcessor.imports`, adds a last-ranked property source:

```
logging.pattern.correlation=[%X{correlationId:-}] 
```

`addLast` means any value the application sets wins. Boot inserts `logging.pattern.correlation` into the default console pattern, which is what makes the id visible in the logs this slice owns. Structured JSON logging stays in SPEC-09.

### 5.2 Exception handler

`ApiExceptionHandler` is a `@RestControllerAdvice` bean.

| Exception | HTTP | Code | `errors` |
|-----------|------|------|----------|
| `BusinessException` | `errorCode.httpStatus()` | `errorCode.code()` | the list on the exception |
| `MethodArgumentNotValidException` | 400 | `VALIDATION_FAILED` | one `ApiError` per field error: `field`, `defaultMessage` |
| `HandlerMethodValidationException` | 400 | `VALIDATION_FAILED` | one `ApiError` per parameter violation |
| `ConstraintViolationException` | 400 | `VALIDATION_FAILED` | property path as `field` |
| `Exception` | 500 | `INTERNAL_ERROR` | empty list |

The handler builds the body only through `ApiResponse.fail`. It never copies `exception.getMessage()` into the body, and it never writes a stack trace into the body. Unexpected exceptions are logged at error with the throwable, so the message and the stack are in the log, next to the correlation id. `BusinessException` is logged at warn with the code and no stack.

Anything that is not one of the rows above, including Spring's `ResponseStatusException`, falls through to `INTERNAL_ERROR`. Later services signal failure with `BusinessException`.

Boot's error page does not produce the body for these cases. The advice runs inside the dispatcher, while the correlation filter is still on the stack, so `Correlation.current()` is bound for error responses too.

### 5.3 Jackson

Boot already builds a Jackson 3 `JsonMapper` and writes dates as ISO-8601 strings. Java time support is built into Jackson 3. This slice does not replace the mapper.

One `JsonMapperBuilderCustomizer` bean (`org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer`) omits nulls:

```java
builder.changeDefaultPropertyInclusion(inclusion ->
    inclusion.withValueInclusion(JsonInclude.Include.NON_NULL));
```

`JsonInclude` stays in `com.fasterxml.jackson.annotation`. The mapper types are `tools.jackson`. The customizer is `@ConditionalOnMissingBean` so a service can replace it. No indent. No Jackson 2.

### 5.4 Request flow

```mermaid
sequenceDiagram
    participant C as Client
    participant F as CorrelationFilter
    participant K as Controller
    participant H as ApiExceptionHandler

    C->>F: HTTP request, X-Correlation-Id optional
    F->>F: Resolve id, set response header, bind ScopedValue, copy MDC
    alt returns ApiResponse.ok
        F->>K: doFilter
        K-->>C: 200 and the success envelope
    else throws BusinessException
        F->>K: doFilter
        K->>H: BusinessException
        H-->>C: status from the error code, error envelope
    else throws anything else
        F->>K: doFilter
        K->>H: Exception
        H->>H: log the throwable
        H-->>C: 500 INTERNAL_ERROR, no exception text
    end
    F->>F: remove MDC
```

## 6. Tests in common-web

One `@SpringBootApplication` in `dev.paymentflow.common.web.it`, which is not a parent of the auto-configuration package, so component scan does not pick up `CommonWebAutoConfiguration`. The imports file is the only way the beans appear. The application has no `@Import`.

A `@RestController` on that application, mapped under `/it` so it cannot be mistaken for a product API:

| Mapping | Behavior |
|---------|----------|
| `GET /it/ok` | returns `ApiResponse.ok` of a small record, and puts `Correlation.current()` in the data |
| `GET /it/business` | throws `BusinessException` with a test `ErrorCode` of status 422 and code `TEST_UNPROCESSABLE`, plus one `ApiError` |
| `GET /it/boom` | throws `IllegalStateException("database password is swordfish")` |
| `POST /it/validate` | `@Valid` body with `@NotNull` on `amount`. Empty body fails validation |

`EnvelopeIT` uses `@SpringBootTest` and `@AutoConfigureMockMvc`. JUnit 6. `OutputCaptureExtension` from `spring-boot-starter-webmvc-test` for the log assertions.

| Spec scenario | Assertion |
|---------------|-----------|
| Success envelope | `GET /it/ok` is 200. Body has `code` `SUCCESS`, `message` `OK`, `data`, `correlationId`, `timestamp`. No `errors` key. `timestamp` matches an ISO-8601 instant |
| Error envelope, business | `GET /it/business` is 422. Body `code` is `TEST_UNPROCESSABLE`, `errors` has the field error, no `data` |
| Error envelope, unexpected | `GET /it/boom` is 500. Body `code` is `INTERNAL_ERROR`. The body does not contain `swordfish` and does not contain `IllegalStateException`. The captured log does contain `swordfish` and the correlation id |
| Correlation, absent | no request header. Response header, body `correlationId`, `data` echo, and the log line are the same UUID |
| Correlation, present | request header `abc-123`. That exact value is the response header, the body, the data echo, and the log line |
| Validation | `POST /it/validate` with `{}` is 400, `code` `VALIDATION_FAILED`, and `errors` contains `amount` |

The validation case is the architecture's error example. It is not a new product scenario. The data echo is how the test shows the id was bound as a `ScopedValue` during the controller, not stuck on the body afterwards.

## 7. Compose

`infra/docker-compose.yml`. Project name `payment-flow`. One network, the Compose default. DNS names are the service names. No Eureka, Consul, Spring Cloud Config, ZooKeeper, or application container.

Local passwords are the image defaults, overridable from the environment: `POSTGRES_PASSWORD` defaults to `postgres`, RabbitMQ uses `guest`/`guest` inside the management image. These are laptop defaults, not production secrets. Nothing else secret is in the file. A real password is exported in the shell or put in `infra/.env`, which is gitignored.

| Service | Image | Host port | Container port | Purpose of the port |
|---------|-------|-----------|----------------|---------------------|
| `postgres` | `postgres:18` | 5432 | 5432 | later services, one database each |
| `kafka` | `apache/kafka:4.4.0` | 9094 | 9094 | host tools |
| `redis` | `redis:8` | 6379 | 6379 | cache and rate limit, later |
| `rabbitmq` | `rabbitmq:4-management` | 5672 and 15672 | 5672 and 15672 | AMQP and the management UI |
| `mailpit` | `axllent/mailpit:<pinned>` | 1025 and 8025 | 1025 and 8025 | SMTP and the web UI |

PostgreSQL 18 stores data under a versioned directory. The named volume mounts `/var/lib/postgresql`, not `/var/lib/postgresql/data`. Database `payment_flow`, user `payment_flow`. No per-service databases yet. Those are created by the spec that owns the service.

Kafka runs combined broker and controller, KRaft only. The `apache/kafka` image drops its built-in defaults as soon as any `KAFKA_*` variable is set, so the file sets the full single-node set and does not set a partial one. `bitnami/kafka` is not used. Its Docker Hub tags are gone.

Listeners:

- `PLAINTEXT://kafka:9092` is what a later container uses.
- `HOST://localhost:9094` is what a process on the laptop uses.
- `CONTROLLER://kafka:9093` is the quorum listener and is not published.

`CLUSTER_ID` is the fixed local id `5L6g3nShT-eMCtK--X86sw`. Replication factors for the offsets topic and the transaction-state log are 1. `KAFKA_LOG_DIRS` is `/var/lib/kafka/data`, on a named volume.

Healthchecks:

| Service | Test |
|---------|------|
| `postgres` | `pg_isready -U payment_flow -d payment_flow` |
| `kafka` | `/opt/kafka/bin/kafka-broker-api-versions.sh --bootstrap-server localhost:9092` |
| `redis` | `redis-cli ping` |
| `rabbitmq` | `rabbitmq-diagnostics -q ping` |
| `mailpit` | `/mailpit readyz` |

`docker compose up -d` then `docker compose ps` shows all five healthy. No application joins this file in SPEC-00.

Volumes: `postgres-data`, `kafka-data`, `redis-data`, `rabbitmq-data`. Mailpit is ephemeral.

## 8. CI

`.gitlab-ci.yml`. One stage, one job, `verify`.

- Image `eclipse-temurin:25-jdk`.
- Cache `.m2/repository`.
- Script `./mvnw -B verify`.
- The wrapper is allowed to download Maven. The job does not `apt-get install maven`.

Rules, so a change under `common/` selects the job, and so does a change to the build itself:

- On a merge request or the default branch, when any of these change: `common/**/*`, `pom.xml`, `mvnw`, `mvnw.cmd`, `.mvn/**/*`, `.gitlab-ci.yml`.
- Also when the pipeline is the default branch and there is no diff yet, so the first push still runs.

A docs-only change does not select the job. Path filters that skip untouched future services are the deferred acceptance item. They are not added in this slice. There is nothing but `common/` to filter.

Compose is not started in CI. The spec's CI sentence is build and unit tests.

## 9. Acceptance, traced

| Required check | Where it becomes true |
|----------------|----------------------|
| `./mvnw verify` on Java 25 and Spring Boot 4.2.0 | Root parent, wrapper, Surefire, enforcer |
| Compose brings the five processes up healthy | `infra/docker-compose.yml` |
| `common-core` has `ApiResponse`, `ErrorCode`, `BusinessException`, and no Spring | Section 4, enforcer |
| `common-web` renders both envelopes and the correlation id, with a test per scenario | Section 5 and section 6 |
| CI runs build and unit tests, and `common/` selects that job | Section 8 |

Deferred, not built: CI path filters per future service.
