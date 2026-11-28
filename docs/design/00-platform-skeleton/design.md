# SPEC-00 detailed design — platform skeleton

Design for the accepted [SPEC-00](../../specs/00-platform-skeleton.md). The work is broken into [features and user stories](README.md). It applies the platform baseline and the common-module section of the [architecture](../../architecture/overview.md), plus [ADR 0001](../../adr/0001-java-25-spring-boot-4.md), [ADR 0004](../../adr/0004-correlation-scoped-value.md), [ADR 0005](../../adr/0005-common-modules.md), [ADR 0006](../../adr/0006-api-envelope.md), [ADR 0013](../../adr/0013-maven.md), [ADR 0015](../../adr/0015-no-discovery-or-config-server.md), and [ADR 0016](../../adr/0016-local-open-tools.md).

Versions below are the ones current on 2026-11-28. The parent POM owns them. Patch bumps later are a parent-POM change, not a change scattered through modules.

| Piece | Version |
|-------|---------|
| Java | 25 |
| Spring Boot | 4.2.0 |
| Maven distribution | 3.10.2, pinned by the wrapper |
| Jackson | 3.1.8, managed by the Boot BOM. Not declared by hand |
| Kafka image | `apache/kafka:4.4.0` |
| PostgreSQL image | `postgres:18` |
| Redis image | `redis:8` |
| RabbitMQ image | `rabbitmq:4-management` |
| Mailpit image | `axllent/mailpit:v1.34.0` |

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

A controller reads the id from `Correlation.current()`. Outbound HTTP and Kafka propagation of that id arrive with the gateway and messaging specs. This slice binds the id for one synchronous servlet dispatch and copies it into the MDC.

## 2. Repository

```
payment-flow/
├── pom.xml
├── mvnw
├── mvnw.cmd
├── .mvn/wrapper/maven-wrapper.properties
├── .gitignore
├── .github/workflows/verify.yml
├── common/
│   ├── pom.xml
│   ├── common-core/
│   │   ├── pom.xml
│   │   └── src/
│   │       ├── main/java/dev/paymentflow/common/
│   │       │   ├── correlation/Correlation.java
│   │       │   ├── api/ApiResponse.java
│   │       │   ├── api/ApiError.java
│   │       │   └── error/
│   │       │       ├── ErrorCode.java
│   │       │       ├── CommonErrorCode.java
│   │       │       └── BusinessException.java
│   │       └── test/java/dev/paymentflow/common/
│   │           ├── correlation/CorrelationTest.java
│   │           ├── api/ApiResponseTest.java
│   │           └── error/
│   │               ├── BusinessExceptionTest.java
│   │               └── CommonErrorCodeTest.java
│   └── common-web/
│       ├── pom.xml
│       └── src/
│           ├── main/java/dev/paymentflow/common/web/
│           │   ├── CommonWebAutoConfiguration.java
│           │   ├── CorrelationFilter.java
│           │   ├── CorrelationLoggingEnvironmentPostProcessor.java
│           │   ├── ApiExceptionHandler.java
│           │   └── WebDefaultsProperties.java
│           ├── main/resources/META-INF/spring/
│           │   ├── org.springframework.boot.autoconfigure.AutoConfiguration.imports
│           │   └── org.springframework.boot.env.EnvironmentPostProcessor.imports
│           └── test/java/dev/paymentflow/common/web/
│               ├── it/ItApplication.java
│               ├── it/ItController.java
│               ├── it/ItValidatedController.java
│               ├── it/Echo.java
│               ├── it/ValidateBody.java
│               ├── it/ItErrorCode.java
│               ├── it/EnvelopeIT.java
│               └── WebAutoConfigurationTest.java
├── infra/
│   └── docker-compose.yml
└── docs/
```

Group id `dev.paymentflow`. Artifact versions `0.1.0-SNAPSHOT`. Root packaging `pom`. Base package `dev.paymentflow`.

`.gitignore` is exactly these lines:

```
target/
.idea/
*.iml
.DS_Store
infra/.env
```

No `services/` directory until SPEC-01. The wrapper files are committed. `mvnw` is executable.

`.mvn/wrapper/maven-wrapper.properties` pins the distribution:

```
distributionUrl=https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/3.10.2/apache-maven-3.10.2-bin.zip
```

Produce the scripts with the wrapper plugin (`mvn wrapper:wrapper -Dmaven=3.10.2`) and commit `mvnw`, `mvnw.cmd`, and that properties file. The downloaded Maven distribution stays out of git. The acceptance command is `./mvnw verify` from the root. That is the `mvn verify` the spec requires, with the distribution pinned by the wrapper.

## 3. Parent POM

The root POM is the parent. `relativePath` is empty because the parent is resolved from Maven Central, not from a checkout.

```xml
<parent>
  <groupId>org.springframework.boot</groupId>
  <artifactId>spring-boot-starter-parent</artifactId>
  <version>4.2.0</version>
  <relativePath/>
</parent>

<groupId>dev.paymentflow</groupId>
<artifactId>payment-flow</artifactId>
<version>0.1.0-SNAPSHOT</version>
<packaging>pom</packaging>

<properties>
  <java.version>25</java.version>
</properties>

<modules>
  <module>common</module>
</modules>
```

`java.version` is the only version property this slice adds. The Boot parent turns it into `maven.compiler.release`, sets `maven.compiler.parameters` to true, sets UTF-8 source encoding, and manages the compiler and Surefire. Surefire on this line runs JUnit 6. Child modules do not redeclare those, and they do not declare versions for anything the BOM manages. Parameter names stay in the class files, which is what method-validation errors use as the field name.

`pluginManagement` in the root adds `maven-enforcer-plugin` 3.5.0 and nothing else. Only `common-core` binds an execution. No `spring-boot-maven-plugin` anywhere in this slice. Neither common module is a bootable jar.

`common/pom.xml` is an aggregator. Its parent is `dev.paymentflow:payment-flow:0.1.0-SNAPSHOT`. Packaging `pom`. Artifact id `common`. Modules `common-core` and `common-web`, in that order. A service added later is a new root module. It does not sit under `common`.

### 3.1 common-core POM

Parent `dev.paymentflow:common:0.1.0-SNAPSHOT`. Artifact id `common-core`. The compile classpath is the JDK. The only dependency is test-scoped `org.junit.jupiter:junit-jupiter`, version omitted. Tests in this module use `org.junit.jupiter.api.Assertions`. AssertJ is not on this classpath.

The enforcer execution is bound here, so `./mvnw verify` fails when Spring appears, including transitively and in test scope:

```xml
<build>
  <plugins>
    <plugin>
      <groupId>org.apache.maven.plugins</groupId>
      <artifactId>maven-enforcer-plugin</artifactId>
      <executions>
        <execution>
          <id>ban-spring</id>
          <goals>
            <goal>enforce</goal>
          </goals>
          <configuration>
            <rules>
              <bannedDependencies>
                <searchTransitive>true</searchTransitive>
                <excludes>
                  <exclude>org.springframework:*</exclude>
                  <exclude>org.springframework.boot:*</exclude>
                </excludes>
              </bannedDependencies>
            </rules>
          </configuration>
        </execution>
      </executions>
    </plugin>
  </plugins>
</build>
```

`common-web` does not bind this rule.

### 3.2 common-web POM

Parent `dev.paymentflow:common:0.1.0-SNAPSHOT`. Artifact id `common-web`. Dependencies, versions omitted:

```xml
<dependencies>
  <dependency>
    <groupId>dev.paymentflow</groupId>
    <artifactId>common-core</artifactId>
    <version>${project.version}</version>
  </dependency>
  <dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-webmvc</artifactId>
  </dependency>
  <dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-validation</artifactId>
  </dependency>
  <dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-webmvc-test</artifactId>
    <scope>test</scope>
  </dependency>
</dependencies>
```

`common-core` is not in the BOM, so its version is `${project.version}`. The starters are. `spring-boot-autoconfigure` arrives transitively through `spring-boot-starter-webmvc` and is not declared again. No configuration-processor dependency. No `spring-boot-maven-plugin`.

## 4. common-core

Artifact `common-core`. No Spring dependency, compile or test. The enforcer rule in section 3.1 is the acceptance check "it does not depend on Spring", enforced by `./mvnw verify` rather than by inspection. No Jackson dependency either. The records carry no Jackson annotations. Serialization is entirely the mapper in `common-web`.

### 4.1 Types

```
dev.paymentflow.common.correlation.Correlation
dev.paymentflow.common.api.ApiResponse
dev.paymentflow.common.api.ApiError
dev.paymentflow.common.error.ErrorCode
dev.paymentflow.common.error.CommonErrorCode
dev.paymentflow.common.error.BusinessException
```

`ErrorCode` lives next to `BusinessException`, not next to the envelope records. `ApiResponse.fail` depends on the interface. A service enum implements the interface and stays in that service.

`Correlation` holds the id for the whole monorepo, including the gateway later, which uses `common-core` and not `common-web`. It is a utility class: `public final`, private constructor, no instances.

```java
public final class Correlation {
    public static final String HEADER = "X-Correlation-Id";
    public static final String MDC_KEY = "correlationId";
    public static final ScopedValue<String> ID = ScopedValue.newInstance();

    private Correlation() {
    }

    public static String current() {
        return ID.isBound() ? ID.get() : null;
    }
}
```

The id is not a thread local. `current()` returns null when `ID` is unbound. Callers do not clear it. The binding ends when the `ScopedValue` scope ends. Logging still reads a thread local, so `common-web` copies `current()` into the MDC under `MDC_KEY` and removes it when the request ends. ADR 0004. A raw thread started inside a controller does not see the binding. This slice has no `@Async` and no asynchronous dispatch.

```java
public interface ErrorCode {
    String code();
    int httpStatus();
    String defaultMessage();
}
```

The interface is not sealed. Implementations live in other jars. `httpStatus` is an `int` because this module cannot see Spring's `HttpStatus`. `code()` is the wire value, stable, screaming snake case. `defaultMessage()` is the sentence a client sees. There is no argument list and no interpolation. A different sentence is a different `ErrorCode`. A value that belongs to one field goes in `ApiError.message`.

`CommonErrorCode` is the only enum here. Service codes (`PAYMENT_…`, `ACCOUNT_…`, `IDENTITY_…`) stay in those services.

| Constant | HTTP | Default message |
|----------|------|-----------------|
| `VALIDATION_FAILED` | 400 | Request is invalid |
| `INTERNAL_ERROR` | 500 | An unexpected error occurred |

```java
public enum CommonErrorCode implements ErrorCode {
    VALIDATION_FAILED(400, "Request is invalid"),
    INTERNAL_ERROR(500, "An unexpected error occurred");

    private final int httpStatus;
    private final String defaultMessage;

    CommonErrorCode(int httpStatus, String defaultMessage) {
        this.httpStatus = httpStatus;
        this.defaultMessage = defaultMessage;
    }

    @Override
    public String code() {
        return name();
    }

    @Override
    public int httpStatus() {
        return httpStatus;
    }

    @Override
    public String defaultMessage() {
        return defaultMessage;
    }
}
```

`SUCCESS` is not an error code. The enum is not serialized. `ApiResponse.fail` copies `code()` into the record.

```java
public record ApiError(String field, String message) {}
```

Both components are strings. `field` is a property path (`amount`, `address.city`, `items[0].name`), a parameter name, or null for a cross-parameter violation. `message` is the sentence for that field. The rejected value is not a component.

```java
public record ApiResponse<T>(
    String code,
    String message,
    T data,
    List<ApiError> errors,
    String correlationId,
    Instant timestamp) {

    public static final String SUCCESS_CODE = "SUCCESS";
    public static final String SUCCESS_MESSAGE = "OK";

    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(
            SUCCESS_CODE,
            SUCCESS_MESSAGE,
            data,
            null,
            Correlation.current(),
            Instant.now());
    }

    public static ApiResponse<Void> fail(ErrorCode errorCode, List<ApiError> errors) {
        return new ApiResponse<>(
            errorCode.code(),
            errorCode.defaultMessage(),
            null,
            List.copyOf(errors),
            Correlation.current(),
            Instant.now());
    }
}
```

`ok` may be called with null. `data` is then null and Jackson omits it. `errors` is null, not an empty list, so Jackson omits it.

`fail` requires a non-null `ErrorCode` and a non-null list. `List.copyOf` rejects a null list and a null element with `NullPointerException`. The handler always passes a list. An empty list stays an empty list, so an error body always contains `errors`, possibly `[]`. The copy is unmodifiable. Changing the list the caller passed in after `fail` returns does not change the record. `data` is null.

Both factories read `Correlation.current()` and `Instant.now()` at construction. The id is not filled in later by the mapper. A value built outside a bound scope has a null `correlationId`, and Jackson omits it. There is no `Clock` parameter in this slice. Tests assert that `timestamp` is non-null. They do not freeze the clock.

There is no other factory and no builder. `fail` does not take a message override.

There is no `ResponseBodyAdvice` that wraps controller return values. A controller that wants the envelope returns `ApiResponse.ok(data)`. The HTTP status is not inside the envelope. Returning the record directly is 200. A later controller that needs 202 returns `ResponseEntity.status(202).body(ApiResponse.ok(data))`.

```java
public class BusinessException extends RuntimeException {
    private final ErrorCode errorCode;
    private final List<ApiError> errors;

    public BusinessException(ErrorCode errorCode) {
        this(errorCode, List.of());
    }

    public BusinessException(ErrorCode errorCode, List<ApiError> errors) {
        super(errorCode.code());
        this.errorCode = errorCode;
        this.errors = List.copyOf(errors);
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }

    public List<ApiError> getErrors() {
        return errors;
    }
}
```

The class is not final. The architecture allows subclasses, and the handler catches the base type, so a subclass needs no handler of its own. This slice declares no subclass.

It is a `RuntimeException` so a future transaction rolls back when it is thrown. The exception message is the code, for logs. `getMessage()` returns `errorCode.code()`. The JSON `message` is `errorCode.defaultMessage()`, and the handler is the only place that chooses it. No constructor takes a free-text client message or a `Throwable` cause. A more specific sentence is a new `ErrorCode`. The stack is filled in as usual. The handler chooses not to log it.

`errorCode` is required. A null code fails in the constructor when `code()` is called. `List.copyOf` gives the same null rules as `fail`. `getErrors()` returns the unmodifiable copy. `getErrors().add(...)` throws `UnsupportedOperationException`.

### 4.2 JSON shape

Nulls are omitted by the mapper in `common-web`, not by annotations on these records. `Instant` is written as ISO-8601 UTC by Boot's Jackson 3 mapper: calendar date, `T`, time, optional fractional seconds, and the suffix `Z`. A value with no fraction has no decimal point. Field order follows the record component order. The mapper does not sort properties alphabetically.

Success, including a nested object:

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

The sentence `must be greater than 0` in that example is an `ApiError` a caller put on a `BusinessException`. Bean Validation's own message for `@NotNull` is the provider's default, `must not be null`. Tests that go through the validator assert the field name, not that sentence.

The architecture's short `correlationId` is an abbreviation. The value this slice generates is a UUID string from `UUID.randomUUID().toString()`: 36 lowercase hexadecimal characters, hyphens in the 8-4-4-4-12 positions. An error response is never HTTP 200. `data` is absent on errors. `errors` is absent on success. `ok(null)` omits `data` and still has `code` `SUCCESS`. An empty error list is present as `[]`.

Content type on the wire is `application/json`. Tests accept it with `contentTypeCompatibleWith`, so a charset parameter does not fail the assertion.

### 4.3 Unit tests

JUnit 6, Jupiter assertions, no Spring, no Jackson. `Correlation.ID` is unbound at the start of each test. A test that binds it uses `ScopedValue.where(Correlation.ID, "abc").run(...)` and does not leak the binding.

`CorrelationTest`:

- `current()` is null when `ID` is unbound.
- Inside `ScopedValue.where(Correlation.ID, "abc").run(...)`, `current()` returns `abc`.

`ApiResponseTest`:

- `ok` of a string sets `SUCCESS`, `OK`, that string, a null error list, a null correlation id when `ID` is unbound, and a non-null timestamp.
- `ok(null)` has null `data` and a null error list.
- Inside `ScopedValue.where(Correlation.ID, "abc").run(...)`, `ok` copies `abc`.
- `fail(CommonErrorCode.INTERNAL_ERROR, List.of())` sets `INTERNAL_ERROR`, `An unexpected error occurred`, null data, and an empty error list.
- `fail` with one `ApiError` keeps that field and message. Appending to the input list after `fail` returns leaves the record's list unchanged. `response.errors().add(...)` throws `UnsupportedOperationException`.

`CommonErrorCodeTest`:

- `VALIDATION_FAILED` is status 400 and message `Request is invalid`. `code()` is `VALIDATION_FAILED`.
- `INTERNAL_ERROR` is status 500 and message `An unexpected error occurred`. `code()` is `INTERNAL_ERROR`.

`BusinessExceptionTest`:

- `new BusinessException(CommonErrorCode.VALIDATION_FAILED)` has message `VALIDATION_FAILED`, that error code, and an empty error list.
- The two-argument constructor keeps the code and a copy of the list. Mutating the input list after construction leaves `getErrors()` unchanged.

## 5. common-web

Artifact `common-web`. It is an auto-configuration library. A future service adds the dependency and does not `@Import` it and does not component-scan `dev.paymentflow`.

```
dev.paymentflow.common.web.CommonWebAutoConfiguration
dev.paymentflow.common.web.CorrelationFilter
dev.paymentflow.common.web.CorrelationLoggingEnvironmentPostProcessor
dev.paymentflow.common.web.ApiExceptionHandler
dev.paymentflow.common.web.WebDefaultsProperties
```

Registration file, one class name per line, no `spring.factories`:

`src/main/resources/META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`

```
dev.paymentflow.common.web.CommonWebAutoConfiguration
```

`src/main/resources/META-INF/spring/org.springframework.boot.env.EnvironmentPostProcessor.imports`

```
dev.paymentflow.common.web.CorrelationLoggingEnvironmentPostProcessor
```

```java
@AutoConfiguration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@ConditionalOnProperty(prefix = "paymentflow.web", name = "enabled", matchIfMissing = true)
@EnableConfigurationProperties(WebDefaultsProperties.class)
public class CommonWebAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public CorrelationFilter correlationFilter() {
        return new CorrelationFilter();
    }

    @Bean
    @ConditionalOnMissingBean
    public ApiExceptionHandler apiExceptionHandler() {
        return new ApiExceptionHandler();
    }

    @Bean
    @ConditionalOnMissingBean
    public JsonMapperBuilderCustomizer omitNullJsonValues() {
        return builder -> builder.changeDefaultPropertyInclusion(inclusion ->
            inclusion.withValueInclusion(JsonInclude.Include.NON_NULL));
    }
}
```

`paymentflow.web.enabled=false` skips this class, so none of the three beans are created. A service replaces one bean by declaring its own of the same type. `@ConditionalOnMissingBean` matches the return type. A service that declares any `JsonMapperBuilderCustomizer` replaces null-omission and includes null-omission itself if it still wants that. The beans are not composed.

```java
@ConfigurationProperties(prefix = "paymentflow.web")
public class WebDefaultsProperties {
    private boolean enabled = true;

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }
}
```

That is the only property. The class is a JavaBean so Boot can bind it. No `@ConstructorBinding`. No metadata JSON in this slice.

The logging post-processor is registered on its own and is not inside this auto-configuration. `paymentflow.web.enabled=false` does not remove the log pattern. With the filter absent, nothing writes the MDC key, and the pattern renders an empty pair of brackets.

### 5.1 Correlation filter

`CorrelationFilter` extends `OncePerRequestFilter`, annotated `@Order(Ordered.HIGHEST_PRECEDENCE)`. It is not a `@Component`. The `@Bean` method in the auto-configuration creates it. Boot maps a `Filter` bean to `/*` and orders it from `@Order` on the class. It runs outside later security filters so SPEC-01 inherits the binding.

The class does not override `shouldNotFilter`, `shouldNotFilterAsyncDispatch`, or `shouldNotFilterErrorDispatch`. The defaults skip `ASYNC` and `ERROR` dispatches. This slice serves the `REQUEST` dispatch. The scope lives for that `doFilter` call. There is no `DeferredResult`, `Callable`, or `WebAsyncTask` in the test application.

The filter does not log. It does not read the body. It does not wrap the request. The request header stays as the client sent it, including a value this filter rejects. Anything that needs the id calls `Correlation.current()`.

For each request, in `doFilterInternal`:

1. Resolve the id from `request.getHeader(Correlation.HEADER)`. The servlet API returns the first value and treats the name as case-insensitive. Later values are ignored, including when the first value is rejected.
2. Set the response header `Correlation.HEADER` to the resolved id with `setHeader`, before the chain runs. The spec requires the id in the body and the logs. The response header is the same value so a client can read it without parsing the body.
3. `MDC.put(Correlation.MDC_KEY, id)` from SLF4J.
4. `ScopedValue.where(Correlation.ID, id).call(...)` around `chain.doFilter`. `call` is used because `run` cannot throw the checked exceptions from the servlet chain. Catch `ServletException` and `IOException` and rethrow them. Catch `RuntimeException` and rethrow it. For any other `Exception`, rethrow the cause when it is a `ServletException` or an `IOException`. `call` propagates the lambda's exceptions. The extra cause branch covers a wrapper if the compiler widens the thrown type.
5. In a `finally` around that call, `MDC.remove(Correlation.MDC_KEY)`. Removal happens when the chain throws and when it returns. A pooled container thread must not keep the id.

Default console output does not print MDC keys. `CorrelationLoggingEnvironmentPostProcessor` implements `org.springframework.boot.env.EnvironmentPostProcessor`. `postProcessEnvironment` adds a last-ranked `MapPropertySource` named `paymentflowCorrelationLogging` with one entry:

```
logging.pattern.correlation=[%X{correlationId:-}] 
```

The value ends with a space, so the bracket group does not stick to the logger name that follows it in Boot's console pattern. `addLast` means any value the application sets wins. Boot inserts `logging.pattern.correlation` into the default console pattern as `${LOG_CORRELATION_PATTERN:-}`. `%X{correlationId:-}` prints the MDC value, or nothing when the key is absent, and the brackets stay. An id in the capture during `GET /it/ok` was printed from that pattern while `MDC.put` was in effect. Structured JSON logging stays in SPEC-09. The post-processor is not gated by `paymentflow.web.enabled`, as section 5 says.

Resolution:

| Incoming header | Resolved id |
|-----------------|-------------|
| Absent (`getHeader` returns null) | `UUID.randomUUID().toString()` |
| `String.trim()` is empty | a new UUID |
| `trim().length()` greater than 128 | a new UUID |
| Any `Character.isISOControl` in the trimmed value | a new UUID |
| Otherwise | the trimmed value |

`trim` is `String.trim`, which strips code points at or below U+0020. Length is `String.length` in UTF-16 code units. 128 is accepted. 129 is rejected. A rejected value is not copied into the response, the scope, or the MDC.

Controller exceptions do not escape `doFilter`. `DispatcherServlet` handles them with the advice while this filter is still on the stack, so `Correlation.current()` is bound for error responses too, and the MDC entry is still present when the handler logs. An exception thrown by a filter that runs inside this one is not turned into the envelope. This slice registers no other filter.

### 5.2 Exception handler

`ApiExceptionHandler` is a `@RestControllerAdvice` created as a `@Bean`. Spring MVC detects advice beans in the context. Component scan does not need to see the class. The logger is SLF4J, `LoggerFactory.getLogger(ApiExceptionHandler.class)`.

| Exception | HTTP | Code | `errors` | Log |
|-----------|------|------|----------|-----|
| `BusinessException` | `errorCode.httpStatus()` | `errorCode.code()` | the list on the exception | warn, the code, no throwable |
| `MethodArgumentNotValidException` | 400 | `VALIDATION_FAILED` | one `ApiError` per `ObjectError` | none |
| `HandlerMethodValidationException` | 400 | `VALIDATION_FAILED` | one `ApiError` per parameter or cross-parameter error | none |
| `ConstraintViolationException` | 400 | `VALIDATION_FAILED` | one `ApiError` per violation | none |
| `Exception` | 500 | `INTERNAL_ERROR` | empty list | error, with the throwable |

The handler builds the body only through `ApiResponse.fail`. It never copies `exception.getMessage()` into the body, and it never writes a stack trace into the body. Status is set on the `ResponseEntity`. There is no `@ResponseStatus` and no `@ExceptionHandler(ResponseStatusException.class)`.

`BusinessException`:

```java
@ExceptionHandler(BusinessException.class)
ResponseEntity<ApiResponse<Void>> handleBusiness(BusinessException exception) {
    log.warn("Business failure {}", exception.getErrorCode().code());
    return ResponseEntity
        .status(exception.getErrorCode().httpStatus())
        .body(ApiResponse.fail(exception.getErrorCode(), exception.getErrors()));
}
```

The warn call does not pass the exception. A subclass is handled here. The status is the int from the code, passed through. The test code uses 422.

`MethodArgumentNotValidException`: walk `getBindingResult().getAllErrors()`. For a `FieldError`, `field` is `getField()` unchanged, so a nested path stays `address.city`. For any other `ObjectError`, `field` is `getObjectName()`. `message` is `getDefaultMessage()` when that is non-null, otherwise `getCode()`. Do not append `getRejectedValue()`.

`HandlerMethodValidationException` extends `ResponseStatusException`. Its own handler method is what keeps it off the 500 path. This slice always responds 400 for this type, including a violation reported on a return value. Walk `visitResults` with a `HandlerMethodValidationException.Visitor`:

- `ParameterErrors` (`requestBody`, `modelAttribute`, `requestPart`): the same `ObjectError` rules as above.
- Every other parameter callback, and `other`: one `ApiError` per `getResolvableErrors()` entry. `field` is `result.getMethodParameter().getParameterName()`. When the name is null, `field` is `arg` plus the parameter index. `message` is `MessageSourceResolvable.getDefaultMessage()` when non-null, otherwise the first code.
- `getCrossParameterValidationResults()`: one `ApiError` each, `field` null, `message` from the resolvable the same way.

`ConstraintViolationException`: one `ApiError` per violation. `field` is `getPropertyPath().toString()`. `message` is `getMessage()`. Do not read `getInvalidValue()`.

`Exception`, the last method:

```java
@ExceptionHandler(Exception.class)
ResponseEntity<ApiResponse<Void>> handleUnexpected(Exception exception) {
    log.error("Unhandled exception", exception);
    return ResponseEntity
        .status(CommonErrorCode.INTERNAL_ERROR.httpStatus())
        .body(ApiResponse.fail(CommonErrorCode.INTERNAL_ERROR, List.of()));
}
```

Spring selects the most specific handler method. The catch-all does not see the four types above. A cause is not unwrapped: a `BusinessException` nested inside another exception takes the 500 path.

These types have no row of their own and take the 500 path. A later spec adds a row when a service needs a more specific status:

| Exception | When it happens |
|-----------|-----------------|
| `ResponseStatusException`, other than `HandlerMethodValidationException` | a framework status this slice does not map |
| `HttpMessageNotReadableException` | a body Jackson cannot read, or a missing body |
| `HttpRequestMethodNotSupportedException` | the verb does not match |
| `HttpMediaTypeNotSupportedException` | the content type does not match |
| `MissingServletRequestParameterException` | a required parameter is absent |
| `NoHandlerFoundException`, `NoResourceFoundException` | no controller matched |

Boot's error page does not produce the body for controller exceptions. The advice runs inside the dispatcher, while the correlation filter is still on the stack.

### 5.3 Jackson

Boot already builds a Jackson 3 `JsonMapper` and writes dates as ISO-8601 strings. Java time support is built into Jackson 3. This slice does not replace the mapper, does not register a `JavaTimeModule`, and does not set a date format.

One `JsonMapperBuilderCustomizer` bean (`org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer`) omits nulls. The builder type is `tools.jackson.databind.json.JsonMapper.Builder`.

```java
builder.changeDefaultPropertyInclusion(inclusion ->
    inclusion.withValueInclusion(JsonInclude.Include.NON_NULL));
```

`JsonInclude` stays in `com.fasterxml.jackson.annotation`. The mapper types are `tools.jackson`. Value inclusion changes. Content inclusion is left at the default, which is enough for the envelope fields. The customizer is `@ConditionalOnMissingBean` so a service can replace it. No indent. No Jackson 2.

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

The handler logs before `doFilter` returns, so the MDC entry is present on that line. The `finally` block removes it afterwards.

### 5.5 What a service does

A service module depends on `common-web`. It declares `@SpringBootApplication` on its own package, not on `dev.paymentflow`. The imports file loads the auto-configuration. A controller returns `ApiResponse.ok(data)` or throws `BusinessException`. It reads the id with `Correlation.current()`.

Replacing the filter means declaring a `CorrelationFilter` bean, or a bean of that type. Replacing the handler means declaring an `ApiExceptionHandler` bean. Setting `paymentflow.web.enabled=false` drops the filter, the handler, the properties bean, and the null-omission customizer together.

## 6. Tests in common-web

One `@SpringBootApplication` in `dev.paymentflow.common.web.it`, which is not a parent of the auto-configuration package, so component scan does not pick up `CommonWebAutoConfiguration`. The imports file is the only way the beans appear. The application has no `@Import` and no `scanBasePackages`.

`Echo` is `record Echo(String correlationId)`. `ValidateBody` is `record ValidateBody(@NotNull BigDecimal amount)`. `ItErrorCode` is a test enum, not in main:

```java
enum ItErrorCode implements ErrorCode {
    TEST_UNPROCESSABLE(422, "Cannot be processed");
    // code() returns name(); httpStatus and defaultMessage from the constructor
}
```

`ItController` is a `@RestController` with no `@Validated`. Class-level `@Validated` would turn the body endpoint into method validation and hide `MethodArgumentNotValidException`.

| Mapping | Behavior |
|---------|----------|
| `GET /it/ok` | returns `ApiResponse.ok(new Echo(Correlation.current()))`. Logs the fixed message `it-ok` at info through SLF4J. The message does not contain the id |
| `GET /it/business` | throws `new BusinessException(ItErrorCode.TEST_UNPROCESSABLE, List.of(new ApiError("amount", "must be greater than 0")))` |
| `GET /it/boom` | throws `new IllegalStateException("database password is swordfish")` |
| `POST /it/validate` | `@Valid @RequestBody ValidateBody`. A body of `{}` with `Content-Type: application/json` fails `@NotNull` on `amount` |
| `GET /it/constraint` | builds a bean with a `@NotNull` field left null, validates it with `Validation.buildDefaultValidatorFactory().getValidator()`, and throws `new ConstraintViolationException(violations)` |

`ItValidatedController` is a separate `@RestController` annotated `@Validated`:

| Mapping | Behavior |
|---------|----------|
| `GET /it/param` | `@RequestParam(name = "amount", required = false) @NotNull String amount`. A request with no query string fails method validation |

`required = false` matters. A missing required parameter becomes `MissingServletRequestParameterException`, which is the 500 path, and never reaches the `@NotNull` check.

`EnvelopeIT` uses `@SpringBootTest` and `@AutoConfigureMockMvc` (`org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc`). JUnit 6. `@ExtendWith(OutputCaptureExtension.class)` with a `CapturedOutput` parameter (`org.springframework.boot.test.system`). `addFilters` stays at its default, true, so the correlation filter runs. Assertions use MockMvc matchers. JSON paths below are the contract.

| Spec scenario | Assertion |
|---------------|-----------|
| Success envelope | `GET /it/ok` is 200 and `application/json`. Body has `code` `SUCCESS`, `message` `OK`, `data.correlationId`, `correlationId`, `timestamp`. `jsonPath("$.errors").doesNotExist()`. `timestamp` matches `^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}(\.\d+)?Z$` |
| Error envelope, business | `GET /it/business` is 422. Body `code` is `TEST_UNPROCESSABLE`, `message` is `Cannot be processed`, `errors[0].field` is `amount`, `errors[0].message` is `must be greater than 0`. `jsonPath("$.data").doesNotExist()`. The capture contains `Business failure TEST_UNPROCESSABLE` and does not contain `BusinessException` |
| Error envelope, unexpected | `GET /it/boom` is 500. Body `code` is `INTERNAL_ERROR`, `message` is `An unexpected error occurred`, `errors` is an empty array. The body does not contain `swordfish` and does not contain `IllegalStateException`. The capture contains `swordfish`, `IllegalStateException`, and the same correlation id as the body |
| Correlation, absent | no request header. The response header `X-Correlation-Id` matches `^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$`. Body `correlationId`, `data.correlationId`, and the capture (which also contains `it-ok`) are that same value |
| Correlation, present | request header `abc-123`. That exact value is the response header, `correlationId`, `data.correlationId`, and the capture |
| Correlation, rejected | three requests, each replaced with a UUID that is not the submitted text: header `"   "`, a 129-character value, and `"abc\ndef"`. The response header matches the UUID pattern and the body does not contain the submitted text |
| Validation, body | `POST /it/validate` with `{}` and `Content-Type: application/json` is 400, `code` `VALIDATION_FAILED`, `message` `Request is invalid`, and `errors` contains field `amount` |
| Validation, parameter | `GET /it/param` with no query string is 400, `code` `VALIDATION_FAILED`, and `errors` contains field `amount` |
| Validation, constraint | `GET /it/constraint` is 400, `code` `VALIDATION_FAILED`, and `errors` is non-empty |

The data echo is how the test shows the id was bound as a `ScopedValue` during the controller. The controller log message is a fixed token so a capture that contains the id got it from the MDC pattern, not from the message.

`WebAutoConfigurationTest` uses `org.springframework.boot.test.context.runner.WebApplicationContextRunner` with `AutoConfigurations.of(CommonWebAutoConfiguration.class)`. This runner does not load `EnvironmentPostProcessor.imports`. The log pattern is covered by `EnvelopeIT`.

| Context | Assertion |
|---------|-----------|
| Runner defaults | a single `CorrelationFilter`, a single `ApiExceptionHandler`, a single `JsonMapperBuilderCustomizer` |
| `paymentflow.web.enabled=false` | none of those three beans |
| A user configuration declares its own `CorrelationFilter` | one `CorrelationFilter`, and it is the user bean |

## 7. Compose

`infra/docker-compose.yml`. Project name `payment-flow` via the top-level `name` key, so the volume prefix is `payment-flow_` from any working directory. One network, the Compose default. DNS names are the service names. No `container_name`. No `restart`. No Eureka, Consul, Spring Cloud Config, ZooKeeper, or application container.

Run from `infra/` so Compose reads `infra/.env` when it exists:

```
docker compose up -d
docker compose ps
```

All five services report `healthy`. No application joins this file in SPEC-00. A later service joins the same file and uses the hostnames `postgres`, `kafka`, `redis`, `rabbitmq`, and `mailpit`.

Local passwords are the image defaults, overridable from the environment. `POSTGRES_PASSWORD` defaults to `postgres` through Compose substitution `${POSTGRES_PASSWORD:-postgres}`. RabbitMQ's user and password stay `guest` / `guest`. Redis has no password. These are laptop defaults, not production secrets. Nothing else secret is in the file. A real password is exported in the shell or put in `infra/.env`, which is gitignored.

The guest user is refused by the image for any connection that is not the container's loopback, and a published port is such a connection. The file clears `loopback_users` so the laptop can open `localhost:15672` and port 5672 as `guest`. The user is still `guest`.

| Service | Image | Host port | Container port | Purpose of the port |
|---------|-------|-----------|----------------|---------------------|
| `postgres` | `postgres:18` | 5432 | 5432 | later services, one database each |
| `kafka` | `apache/kafka:4.4.0` | 9094 | 9094 | host tools |
| `redis` | `redis:8` | 6379 | 6379 | cache and rate limit, later |
| `rabbitmq` | `rabbitmq:4-management` | 5672 and 15672 | 5672 and 15672 | AMQP and the management UI |
| `mailpit` | `axllent/mailpit:v1.34.0` | 1025 and 8025 | 1025 and 8025 | SMTP and the web UI |

PostgreSQL 18 stores data under a versioned directory inside the mount. The named volume mounts `/var/lib/postgresql`, not `/var/lib/postgresql/data`. Database `payment_flow`, user `payment_flow`. No per-service databases yet. Those are created by the spec that owns the service. The official image fixes ownership of that mount. No `user` key.

Kafka runs combined broker and controller, KRaft only. `hostname` is `kafka` so the quorum voter and the internal advertised listener resolve inside the container. The `apache/kafka` image drops its built-in defaults as soon as any `KAFKA_*` variable is set, so the file sets the full single-node set and does not set a partial one. `bitnami/kafka` is not used. Its Docker Hub tags are gone.

Listeners, bind versus advertise:

- Bind `PLAINTEXT://:9092`, `HOST://:9094`, `CONTROLLER://:9093` on all interfaces.
- Advertise `PLAINTEXT://kafka:9092` for a later container, and `HOST://localhost:9094` for a process on the laptop.
- `CONTROLLER` is the quorum listener. It is not advertised to clients and ports 9092 and 9093 are not published. The healthcheck uses `localhost:9092` from inside the container, which is the `PLAINTEXT` bind.

`KAFKA_INTER_BROKER_LISTENER_NAME` is `PLAINTEXT`. `KAFKA_CONTROLLER_LISTENER_NAMES` is `CONTROLLER`. `KAFKA_CONTROLLER_QUORUM_VOTERS` is `1@kafka:9093`. `KAFKA_LISTENER_SECURITY_PROTOCOL_MAP` maps `PLAINTEXT`, `HOST`, and `CONTROLLER` to `PLAINTEXT`.

`CLUSTER_ID` is the fixed local id `5L6g3nShT-eMCtK--X86sw`. `KAFKA_NODE_ID` is `1`. `KAFKA_PROCESS_ROLES` is `broker,controller`. Replication factor and min-ISR are `1` for the offsets topic, the transaction-state log, and the share-coordinator state topic. Kafka 4 creates that share-coordinator topic, and its default replication factor is 3, which one node cannot satisfy. `KAFKA_GROUP_INITIAL_REBALANCE_DELAY_MS` is `0`. `KAFKA_LOG_DIRS` is `/var/lib/kafka/data`, on the named volume `kafka-data`.

The image creates that directory, gives it to `appuser`, declares it as a `VOLUME`, and runs the process as `appuser`. A named volume mounted there keeps that ownership, which is what lets the entrypoint format the KRaft storage. The file does not set `user`. A different mount path is not writable by `appuser`.

Healthchecks use the exec form. Intervals are part of the file so `healthy` does not wait on Compose's 30 second default.

| Service | Test | start_period | interval | timeout | retries |
|---------|------|--------------|----------|---------|---------|
| `postgres` | `pg_isready -U payment_flow -d payment_flow` | 10s | 5s | 5s | 10 |
| `kafka` | `/opt/kafka/bin/kafka-broker-api-versions.sh --bootstrap-server localhost:9092` | 20s | 5s | 10s | 12 |
| `redis` | `redis-cli ping` | 5s | 5s | 3s | 10 |
| `rabbitmq` | `rabbitmq-diagnostics -q ping` | 20s | 5s | 5s | 12 |
| `mailpit` | `/mailpit readyz` | 5s | 5s | 3s | 10 |

```yaml
name: payment-flow

services:
  postgres:
    image: postgres:18
    environment:
      POSTGRES_USER: payment_flow
      POSTGRES_PASSWORD: ${POSTGRES_PASSWORD:-postgres}
      POSTGRES_DB: payment_flow
    ports:
      - "5432:5432"
    volumes:
      - postgres-data:/var/lib/postgresql
    healthcheck:
      test: ["CMD", "pg_isready", "-U", "payment_flow", "-d", "payment_flow"]
      start_period: 10s
      interval: 5s
      timeout: 5s
      retries: 10

  kafka:
    image: apache/kafka:4.4.0
    hostname: kafka
    ports:
      - "9094:9094"
    environment:
      KAFKA_NODE_ID: 1
      KAFKA_PROCESS_ROLES: broker,controller
      KAFKA_LISTENERS: PLAINTEXT://:9092,HOST://:9094,CONTROLLER://:9093
      KAFKA_ADVERTISED_LISTENERS: PLAINTEXT://kafka:9092,HOST://localhost:9094
      KAFKA_LISTENER_SECURITY_PROTOCOL_MAP: PLAINTEXT:PLAINTEXT,HOST:PLAINTEXT,CONTROLLER:PLAINTEXT
      KAFKA_INTER_BROKER_LISTENER_NAME: PLAINTEXT
      KAFKA_CONTROLLER_LISTENER_NAMES: CONTROLLER
      KAFKA_CONTROLLER_QUORUM_VOTERS: 1@kafka:9093
      KAFKA_OFFSETS_TOPIC_REPLICATION_FACTOR: 1
      KAFKA_TRANSACTION_STATE_LOG_REPLICATION_FACTOR: 1
      KAFKA_TRANSACTION_STATE_LOG_MIN_ISR: 1
      KAFKA_SHARE_COORDINATOR_STATE_TOPIC_REPLICATION_FACTOR: 1
      KAFKA_SHARE_COORDINATOR_STATE_TOPIC_MIN_ISR: 1
      KAFKA_GROUP_INITIAL_REBALANCE_DELAY_MS: 0
      KAFKA_LOG_DIRS: /var/lib/kafka/data
      CLUSTER_ID: 5L6g3nShT-eMCtK--X86sw
    volumes:
      - kafka-data:/var/lib/kafka/data
    healthcheck:
      test: ["CMD", "/opt/kafka/bin/kafka-broker-api-versions.sh", "--bootstrap-server", "localhost:9092"]
      start_period: 20s
      interval: 5s
      timeout: 10s
      retries: 12

  redis:
    image: redis:8
    ports:
      - "6379:6379"
    volumes:
      - redis-data:/data
    healthcheck:
      test: ["CMD", "redis-cli", "ping"]
      start_period: 5s
      interval: 5s
      timeout: 3s
      retries: 10

  rabbitmq:
    image: rabbitmq:4-management
    environment:
      RABBITMQ_SERVER_ADDITIONAL_ERL_ARGS: "-rabbit loopback_users []"
    ports:
      - "5672:5672"
      - "15672:15672"
    volumes:
      - rabbitmq-data:/var/lib/rabbitmq
    healthcheck:
      test: ["CMD", "rabbitmq-diagnostics", "-q", "ping"]
      start_period: 20s
      interval: 5s
      timeout: 5s
      retries: 12

  mailpit:
    image: axllent/mailpit:v1.34.0
    ports:
      - "1025:1025"
      - "8025:8025"
    healthcheck:
      test: ["CMD", "/mailpit", "readyz"]
      start_period: 5s
      interval: 5s
      timeout: 3s
      retries: 10

volumes:
  postgres-data:
  kafka-data:
  redis-data:
  rabbitmq-data:
```

Volumes: `postgres-data`, `kafka-data`, `redis-data`, `rabbitmq-data`. Mailpit is ephemeral. The web UI on port 8025 has no authentication in this slice. It is a local capture box.

## 8. CI

`.github/workflows/verify.yml`. One job, `verify`.

```yaml
name: verify

on:
  pull_request:
    paths:
      - "common/**"
      - "pom.xml"
      - "mvnw"
      - "mvnw.cmd"
      - ".mvn/**"
      - ".github/workflows/verify.yml"
  push:
    branches:
      - develop
    paths:
      - "common/**"
      - "pom.xml"
      - "mvnw"
      - "mvnw.cmd"
      - ".mvn/**"
      - ".github/workflows/verify.yml"

jobs:
  verify:
    runs-on: ubuntu-latest
    container:
      image: eclipse-temurin:25-jdk
    steps:
      - uses: actions/checkout@v7
      - uses: actions/cache@v6
        with:
          path: .m2/repository
          key: maven-repository-${{ hashFiles('**/pom.xml') }}
          restore-keys: maven-repository-
      - name: verify
        run: ./mvnw -B verify
        env:
          MAVEN_OPTS: -Dmaven.repo.local=${{ github.workspace }}/.m2/repository
```

The image is `eclipse-temurin:25-jdk`. The script is `./mvnw -B verify`. The wrapper is allowed to download Maven. The job does not install Maven.

The cache path and the repository Maven writes have to be the same directory. `MAVEN_OPTS` points Maven at `${{ github.workspace }}/.m2/repository`, which is the directory `actions/cache` stores. The default `~/.m2/repository` would miss the cache. A GitHub cache entry is immutable, so the key includes a hash of the POMs and `restore-keys` falls back to the previous `maven-repository-` entry.

A pull request runs when one of the listed paths changes. A push to `develop`, the default branch, runs on the same paths. GitHub includes every file of a branch's first push in that diff, and `github.event.before` is forty zeros, so the first push of `develop` is selected when it contains one of those paths. A later docs-only push matches none of the path lists, so the workflow is not created. A branch push that is neither a pull request nor `develop` does not run this workflow.

Path filters that skip untouched future services are the deferred acceptance item. They are not added in this slice. There is nothing but `common/` to filter.

Compose is not started in CI. The spec's CI sentence is build and unit tests. The job does not start the Compose stack.

## 9. Acceptance, traced

| Required check | Where it becomes true |
|----------------|----------------------|
| `./mvnw verify` on Java 25 and Spring Boot 4.2.0 | Root parent, wrapper 3.10.2, Surefire, enforcer |
| Compose brings the five processes up healthy | `infra/docker-compose.yml` |
| `common-core` has `ApiResponse`, `ErrorCode`, `BusinessException`, and no Spring | Section 4, enforcer |
| `common-web` renders both envelopes and the correlation id, with a test per scenario | Section 5 and section 6 |
| CI runs build and unit tests, and `common/` selects that job | Section 8 |

Deferred, not built: CI path filters per future service.
