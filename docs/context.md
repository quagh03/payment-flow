# Project context

Living picture of this repository for the next session. Specs say what must be true. This file says what the tree contains today.

Update this file at the end of a change that alters that picture. Add one line to the log. Leave the [status board](README.md) and the story checkboxes alone unless the user asked to tick them.

- Updated: 2026-11-28

## What this is

A learning project: a bank customer sends money to an account at another bank through a simulated switch (Napas, Citad, or VNPay). The target shape is a Java monorepo of small services, Kafka, and an orchestrated saga. Almost none of that is built yet.

This is a brownfield tree: the architecture and SPEC-00 are ahead of the code. Read this file before assuming a service, a Compose stack, or a pipeline exists.

## Where the rest of the truth lives

| Question | File |
|----------|------|
| What may every change do? | [constitution.md](constitution.md) |
| What do the words mean? | [glossary.md](glossary.md) |
| How is the system shaped? | [architecture/overview.md](architecture/overview.md) |
| Why was a choice made? | [adr/README.md](adr/README.md) |
| What is the next slice, and is it accepted? | [README.md](README.md) status board, then one file in [specs/](specs/README.md) |
| How is the accepted slice built? | [design/](design/README.md) |

The status board is the human's record. An AI does not move a spec to `done` and does not start the next spec.

## How a session works

1. Read this file, then the constitution if the task is implementation.
2. Code only a spec whose status is `ready`, and only the one the user named. SPEC-00 is the only `ready` spec.
3. Implement the required checks. Leave deferred checks alone.
4. If the change alters what is built, how to build it, or where work stands, update the matching section here and append the log.
5. Do not edit the status board or tick a story unless the user asks.

A question that changes nothing does not need a log line.

`.cursor/rules/project-context.mdc` applies this on every session.

## What exists in the tree

Parent POM `dev.paymentflow:payment-flow:0.1.0-SNAPSHOT`. It extends `spring-boot-starter-parent` **4.2.0** and sets Java to **25**. The only reactor module is `common`. The Maven wrapper is committed (`./mvnw`). `.gitignore` ignores `target/`, `.idea/`, `*.iml`, `.DS_Store`, and `infra/.env`.

`infra/docker-compose.yml` is the local stack. Project name `payment-flow`. Services are `postgres` (`postgres:18`, database and user `payment_flow`, volume at `/var/lib/postgresql`), `kafka` (`apache/kafka:4.4.0`, KRaft, combined broker and controller, host listener `localhost:9094`), `redis` (`redis:8`, no password), `rabbitmq` (`rabbitmq:4-management`, `guest`/`guest` with `loopback_users` cleared), and `mailpit` (`axllent/mailpit:v1.34.0`, ports 1025 and 8025, no volume). No application container. `POSTGRES_PASSWORD` defaults to `postgres`. `infra/.env` is gitignored.

`.github/workflows/verify.yml` has one job, `verify`, in `eclipse-temurin:25-jdk` on `ubuntu-latest`. The script is `./mvnw -B verify`. It does not install Maven and does not start Compose. The cache path is `.m2/repository`, and `MAVEN_OPTS` sets `maven.repo.local` to `${{ github.workspace }}/.m2/repository`. A pull request or a push to `develop` selects the job when `common/**`, `pom.xml`, `mvnw`, `mvnw.cmd`, `.mvn/**`, or the workflow file changes. The first push of `develop` is selected when it includes one of those paths. A docs-only change does not, and neither does a branch push that is not a pull request or `develop`.

There is no `services/`, `simulators/`, or `load-tests/`.

### `common-core` (plain Java)

Package root `dev.paymentflow.common`. No Spring on the compile or test classpath. An enforcer rule fails the build if `org.springframework` or `org.springframework.boot` appears.

| Type | Role |
|------|------|
| `correlation.Correlation` | `ScopedValue` holder. `current()` is null when unbound. |
| `api.ApiResponse` | `ok(data)` and `fail(errorCode, errors)`. Records have no Jackson annotations. |
| `api.ApiError` | One field error: `field`, `message`. |
| `error.ErrorCode` | Interface: `code()`, `httpStatus()`, `defaultMessage()`. Not sealed. |
| `error.CommonErrorCode` | `VALIDATION_FAILED` (400), `INTERNAL_ERROR` (500). `code()` is the enum name. |
| `error.BusinessException` | Unchecked. `getMessage()` is the error code. Carries a copied, unmodifiable error list. No cause and no free-text client message. |

### `common-web` (servlet auto-configuration)

A service gets it by depending on the module. `META-INF/spring/...AutoConfiguration.imports` loads `CommonWebAutoConfiguration`. Callers do not `@Import` it and do not component-scan `dev.paymentflow`.

- Servlet only. `paymentflow.web.enabled=false` turns it off. Each bean is `@ConditionalOnMissingBean`.
- `CorrelationFilter` binds `Correlation.ID` for the `REQUEST` dispatch, copies it into the MDC key `correlationId`, and sets `X-Correlation-Id` before the chain.
- `CorrelationLoggingEnvironmentPostProcessor` adds a last-ranked console pattern prefix `[%X{correlationId:-}] `. An application value wins.
- `ApiExceptionHandler` renders `ApiResponse.fail`. `BusinessException` uses the error code's HTTP status. Validation failures are 400 `VALIDATION_FAILED`. Anything else is 500 `INTERNAL_ERROR` with a fixed message and an empty `errors` list. The body does not include the exception text.
- One `JsonMapperBuilderCustomizer` omits nulls on Boot's Jackson 3 `JsonMapper`. This module does not replace the mapper.

Tests live in `common-web` as MockMvc integration tests under `dev.paymentflow.common.web.it` (`EnvelopeIT` and the `It*` fixtures). `common-core` has unit tests for the envelope, the exception, and the correlation id.

## SPEC-00, against the tree

Spec: [SPEC-00](specs/00-platform-skeleton.md), status `ready`. Design: [00-platform-skeleton](design/00-platform-skeleton/README.md). Build order there is F1, then F2 and F4 in either order, then F3, then F5.

| Feature | In the tree | Story boxes |
|---------|-------------|-------------|
| F1 Reactor | Yes. Parent POM, `common` aggregator, wrapper. | US-1.1 ticked |
| F2 Envelope | Yes. Types and unit tests above, including `ApiResponse.ok`. | US-2.2 and US-2.3 ticked. US-2.1 still open even though `ApiResponseTest` covers its checks. |
| F3 HTTP rendering | Yes. `common-web` as above. | US-3.1 through US-3.5 ticked |
| F4 Local infrastructure | Yes. `infra/docker-compose.yml` as above. | US-4.1 open |
| F5 Pipeline | Yes. `.github/workflows/verify.yml` as above. | US-5.1 ticked |

SPEC-00 acceptance on the spec itself is still all open. Story ticks do not tick the spec.

Not in this slice, on purpose: identity, accounts, payments, `common-security`, `common-messaging`, `common-contracts`, `common-test`, OpenAPI, paging, Prometheus / Grafana / Tempo, virtual threads, and per-service CI path filters.

## Later specs

SPEC-01 is `draft` and now has a design: [01-identity-and-gateway](design/01-identity-and-gateway/README.md). Build order there is F1 and F3 in either order, then F2, then F4. No `services/` module and no `common-security` exist yet. Coding waits until the spec is `ready`.

SPEC-02 through SPEC-09 are `draft` documents only. SPEC-10 and SPEC-11 are `idea`. None of their services exist.

## Log

| Date | Change |
|------|--------|
| 2026-11-28 | Created this file from the tree and the SPEC-00 design. Code present: `common-core`, `common-web`. Absent: Compose, CI, every service. `docs/README.md` points here. `.cursor/rules/project-context.mdc` requires later sessions to read and update this file. |
| 2026-11-28 | Added the SPEC-00 local stack in `infra/docker-compose.yml` (Postgres, Kafka, Redis, RabbitMQ, Mailpit). Removed the empty `infra/docker-compose.yaml` stub. |
| 2026-11-28 | Added `.gitlab-ci.yml`: one `verify` job, `./mvnw -B verify` on Java 25, Maven cache under the project, path rules for `common/` and the build files. |
| 2026-11-28 | Replaced `.gitlab-ci.yml` with `.github/workflows/verify.yml`. Same `verify` job and path rules, on pull requests and pushes to `develop`. Design section 8, US-5.1, and the architecture tree name the workflow. |
| 2026-11-28 | Added the SPEC-01 design under `docs/design/01-identity-and-gateway`. No service code. The spec stays `draft`. |
