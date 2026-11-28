# Payment Flow — Architecture

This is the structural context for the project: what the system is, how the pieces talk, and the rules that apply to every spec. Behavior to build lives in [specs](../specs/README.md). Why a choice was made lives in [decisions](../adr/README.md). What is in progress lives in the [status board](../README.md).

A learning project that simulates a bank's interbank payment platform: a customer transfers money from their account to an account at another bank, and the transfer is routed through a simulated national switch (Napas / Citad) or payment partner (VNPay).

The project is built to practise the skills in the target job description: microservices, event-driven architecture with Kafka, the saga pattern, Apache Camel integration, ISO 8583 / ISO 20022 messaging, PostgreSQL, a cache, and the usual delivery tooling. The job description names Java 17/21 and Spring Boot 3. This project uses the current generation, Java 25+ and Spring Boot 4, because the same skills apply and the newer baseline is what a new codebase should start on.

- **Style:** microservices, monorepo, event-driven, orchestrated saga
- **Stack:** Java 25+, Spring Boot 4, Maven multi-module, PostgreSQL, Kafka, Redis, RabbitMQ, Apache Camel, Docker Compose

Everything that runs is free to run locally, in Docker. Where the job description names a commercial product, the stand-in is the open-source tool that teaches the same skill:

| Job description | This project | License |
|-----------------|--------------|---------|
| IBM MQ | RabbitMQ, AMQP request-reply | MPL-2.0 |
| Oracle | PostgreSQL | PostgreSQL license |
| AWS SQS / SNS | Kafka and RabbitMQ | Apache 2.0 and MPL-2.0 |
| Confluent Platform | Apache Kafka in KRaft mode | Apache 2.0 |
| Flyway Teams | Flyway Community | Apache 2.0. Teams-only features, such as undo migrations, stay unused |
| T24, SmartVista, Napas, Citad, VNPay | Simulators in this repository | — |

jPOS is AGPL-3.0: free to use, with the usual copyleft duty if the running service is offered to other people. Grafana, Tempo, and k6 are AGPL as well. Prometheus is Apache 2.0. The Compose file runs on Docker Engine or Podman.

### Platform baseline

Versions that have to move together. Patch versions stay on whatever is current when a module is created; the parent POM owns them.

| Piece | Baseline | Why it is pinned |
|-------|----------|------------------|
| Java | 25 or newer | 25 is the current LTS. Spring Boot 4 runs on it and, on the 4.2 line, up through Java 27 |
| Spring Boot | 4.x | Brings Spring Framework 7, Jakarta EE 11, Jackson 3, Hibernate ORM 7, and JUnit 6 |
| Servlet container | Tomcat 11 (Servlet 6.1) | The Boot 4 default. Jetty 12.1 is the alternative; Undertow is not supported |
| JSON | Jackson 3 (`tools.jackson`) | Boot 4's mapper. Camel uses its Jackson 3 components |
| Spring Cloud | The release train for Boot 4, Gateway 5.x | 2025.1 (Oakwood) covers Boot 4.0 and 4.1. Take the train that matches the chosen Boot line |
| Apache Camel | 4.22 or newer | First line that supports both Spring Boot 4 and Java 25. 4.22 is the LTS |
| Authorization server | `spring-boot-starter-security-oauth2-authorization-server` | The old Spring Authorization Server project is now part of Spring Security. Its version follows `spring-security.version` |

---

## 1. Scope

### In scope

| # | Use case | Why it is in the project |
|---|----------|--------------------------|
| 1 | Internal transfer between two accounts in the same bank | Warm-up: double-entry ledger, locking, one local transaction, no saga |
| 2 | **Outbound interbank transfer** through a switch | The core flow: saga, Kafka, Camel, ISO messages, timeouts, compensation |
| 3 | Beneficiary name inquiry (look up the account holder at another bank) | A synchronous REST call chain, cached in Redis, to contrast with the async flow |
| 4 | Payment status query and account statement | Read APIs |
| 5 | Notification when a payment completes or fails | A pure event consumer |
| 6 | User login, client registration, and service-to-service authentication | OAuth2 flows, JWT, role and scope based authorization in a self-written identity service |

### Stretch

- Inbound transfer (the switch sends a credit to one of our accounts).
- End-of-day reconciliation against a settlement file from the switch.

### Out of scope

- A real UI. Postman, curl, or k6 scripts are enough.
- Real Napas / Citad / VNPay specifications. Those are not public, so the simulators use the public ISO 8583 and ISO 20022 standards and a VNPay-style signed REST API as stand-ins. The message handling skills transfer; the exact field usage will differ on the job.
- Kubernetes, service mesh, multi-region. Docker Compose is the deployment target.

---

## 2. Architecture overview

```mermaid
flowchart LR
    client["Client: Postman, k6"]

    subgraph edge [Edge]
        gw["api-gateway"]
        idp["identity-service<br/>users, clients, tokens"]
    end

    subgraph core [Core services]
        pay["payment-service<br/>saga orchestrator"]
        acc["account-service<br/>accounts, holds, ledger"]
        integ["integration-service<br/>Apache Camel"]
        noti["notification-service"]
    end

    kafka[["Kafka"]]

    subgraph ext [Simulated external world]
        napas["Napas-sim<br/>ISO 8583 over TCP"]
        citad["Citad-sim<br/>ISO 20022 XML over AMQP"]
        vnpay["VNPay-sim<br/>REST JSON with HMAC"]
    end

    client --> gw
    gw --> idp
    core -. signing keys and service tokens .-> idp
    gw --> pay
    gw --> acc
    pay <--> kafka
    acc <--> kafka
    integ <--> kafka
    kafka --> noti
    integ --> napas
    integ --> citad
    integ --> vnpay
```

### Communication rules

- **Client to system:** REST through the gateway only.
- **Service to service, anything that changes money:** asynchronous commands and events over Kafka. No service calls another service's write API over HTTP.
- **Service to service, read-only lookups:** synchronous REST is allowed (name inquiry is the one example). The caller authenticates with its own service token.
- **System to external parties:** only `integration-service` talks to the outside world. Every other service works with one canonical payment model and never sees an ISO message.
- **Database per service.** One PostgreSQL instance locally, one database per service, no cross-database queries.

---

## 3. Services

| Service | Responsibility | Key technology |
|---------|----------------|----------------|
| `api-gateway` | Routing, JWT validation, rate limiting, correlation ID | Spring Cloud Gateway, Redis rate limiter |
| `identity-service` | Authentication and authorization for users, clients, and services: login, token issuance, roles, scopes, signing keys | Spring Security authorization server, JPA |
| `payment-service` | Payment API, payment lifecycle, idempotency, **saga orchestrator** | Spring MVC, JPA, Kafka, Redis |
| `account-service` | Accounts, balances, holds, transfer limits, **double-entry ledger** | JPA, PostgreSQL, Flyway Community |
| `integration-service` | Rail routing, message translation, connectivity to switches, inquiry and reversal | Apache Camel, Kafka, RabbitMQ, Netty, jPOS |
| `notification-service` | Mock email / SMS on payment events | Kafka consumer, Mailpit |
| `switch-simulator` | Pretends to be Napas, Citad, and VNPay, with injectable failures | Spring Boot, jPOS, RabbitMQ |

### 3.1 api-gateway

- Routes `/api/v1/payments/**` to `payment-service`, `/api/v1/accounts/**` to `account-service`, and the login, token, and user endpoints to `identity-service`.
- Validates the JWT signature locally with the public keys published by `identity-service`, and rejects anonymous traffic on everything except the login and token endpoints.
- Checks the required scope per route.
- Rate limits per user with the Redis-backed limiter, with a stricter limit on the login and token endpoints.
- Generates an `X-Correlation-Id` when the client does not send one.
- The gateway does coarse checks only. Each service validates the JWT again and enforces ownership ("is this the caller's account?"), so nothing depends on the gateway being the only way in.
- It runs on the reactive stack, so it uses `common-core` for the response format and has its own small error handler instead of `common-web`.

### 3.2 identity-service

One place that answers "who is calling, and what may they do" for three kinds of caller.

It is built on the **OAuth2 authorization server in Spring Security**, pulled in with `spring-boot-starter-security-oauth2-authorization-server`. The framework supplies the OAuth 2.1 and OpenID Connect protocol endpoints. Everything around them is written by hand: the user store, the client store, the role and permission model, what goes into a token, key management, lockout, and audit. Hand-writing the protocol endpoints themselves is where security bugs come from, and a custom `/login` that returns a JWT would teach a flow no real identity provider uses.

| Caller | Example | How it authenticates | Token it gets |
|--------|---------|----------------------|---------------|
| **User** | A bank customer, a back-office operator | Authorization code with PKCE. The login form is hosted by `identity-service` | JWT access token with `sub` = user ID, `customer_id`, `roles`, `scope`, plus a refresh token when the client is confidential |
| **Client** | `mobile-app` (public), `backoffice-web` (confidential), `postman` | A registered client: client ID, hashed secret or PKCE, redirect URIs, allowed grants and scopes | None of its own. The client is checked at the token endpoint whenever a user logs in through it |
| **Service** | `payment-service` calling `integration-service` | Client credentials. Every service is a confidential client | JWT access token with `sub` = client ID and service scopes, no user claims |

```mermaid
sequenceDiagram
    participant U as User via client app
    participant G as api-gateway
    participant ID as identity-service
    participant P as payment-service
    participant I as integration-service

    U->>ID: Log in with authorization code and PKCE
    ID-->>U: Access token and refresh token
    U->>G: API call with Bearer token
    G->>G: Verify signature with cached keys, check scope
    G->>P: Forward request and token
    P->>P: Verify token again, check ownership by customer_id
    P->>ID: Client credentials when no valid service token is cached
    ID-->>P: Service token
    P->>I: Name inquiry with service token
    I->>I: Verify token, require the inquiry scope
```

**Authorization model**

- Role-based: a user has roles, a role has permissions. Starting roles are `CUSTOMER`, `OPERATOR`, and `ADMIN`.
- Permissions are the OAuth2 scopes: `payments:write`, `payments:read`, `accounts:read`, `payments:review`, `identity:admin`.
- A user token carries the intersection of what the client is allowed to request and what the user's roles grant. A stolen low-privilege client cannot obtain an admin scope, and an admin logging in through the mobile app gets only mobile scopes.
- Service scopes such as `integration:inquiry` are granted only to service clients, so a user token can never call an internal endpoint.
- Enforcement happens in three layers: route-level scope at the gateway, `@PreAuthorize` on the use case in each service, and the ownership check against `customer_id` in the domain.

**Tokens and keys**

- Access tokens are JWTs signed with RS256 and live for about 10 minutes. Services verify them locally using the key set at `/oauth2/jwks`, so `identity-service` is not called on every request.
- Refresh tokens are opaque, stored server-side, and rotated on every use.
- Signing keys carry a `kid`. Rotation publishes the new key in the key set before signing with it, and keeps the old one until its tokens have expired. Private keys come from a keystore or environment variable, never from the repository.
- Logout revokes the refresh token. Access tokens expire on their own; a Redis denylist of token IDs checked at the gateway is an optional exercise for immediate cut-off.
- Passwords and client secrets are hashed with Argon2 or BCrypt through `DelegatingPasswordEncoder`. Accounts lock after repeated failed logins, and every login attempt is audited.

**APIs**

- Protocol endpoints, in their standard formats: `/oauth2/authorize`, `/oauth2/token`, `/oauth2/jwks`, `/oauth2/revoke`, `/oauth2/introspect`, `/userinfo`, `/.well-known/openid-configuration`.
- Management endpoints, in the common response format: `POST /api/v1/users` to register, `GET /api/v1/users/me`, `PUT /api/v1/users/me/password`, and `/api/v1/admin/users`, `/api/v1/admin/roles`, `/api/v1/admin/clients` for administrators.

Main tables: `app_user`, `role`, `permission`, `user_role`, `role_permission`, `login_audit`, plus the authorization server tables `oauth2_registered_client`, `oauth2_authorization`, `oauth2_authorization_consent`.

**Boundaries**

- `identity-service` knows users, not bank accounts. The `customer_id` claim is the only link to `account-service`, and seed data creates matching pairs locally.
- It does not secure Kafka. Service identity on the broker would be SASL plus ACLs, which is out of scope; the local broker is unauthenticated.
- Partner callbacks on the VNPay-sim rail are authenticated by HMAC signature, not by tokens.
- The token issuer is the public URL through the gateway, while services fetch keys over the internal network. Configure the key set URL and the expected issuer separately in each service.
- Postman supports authorization code with PKCE directly. k6 performs the login in its setup step and reuses the tokens.

### 3.3 payment-service

The entry point for payments and the owner of the payment lifecycle.

- `POST /api/v1/payments/transfers` validates the request, stores the payment, and returns `202 Accepted` with a payment ID. The outcome arrives later.
- `GET /api/v1/payments/{id}` returns the current status.
- `GET /api/v1/beneficiaries/lookup` does the name inquiry through `integration-service` over REST and caches the result in Redis for a few minutes.
- **Idempotency:** the client sends an `Idempotency-Key` header. A unique constraint on `(customer_id, idempotency_key)` is the guarantee; Redis is a fast path in front of it. A retried request returns the original payment instead of creating a second one.
- **Saga orchestrator:** reacts to replies from the other services and decides the next command. See section 4.
- **Stuck-payment sweeper:** a scheduled job finds payments that have waited too long in a step and triggers an inquiry or a retry.

Main tables: `payment`, `payment_status_history`, `outbox`, `processed_message`.

### 3.4 account-service

Plays the role of the core banking system (what T24 would be in a real bank).

- **Accounts:** customer accounts plus internal accounts, such as the clearing account for each switch.
- **Holds:** reserving money for a pending payment reduces the available balance without touching the ledger balance. A hold ends as either *captured* or *released*.
- **Limits:** per-transaction and daily limits, checked and updated in the same database transaction as the hold.
- **Double-entry ledger:** every money movement is one journal entry with balanced debit and credit lines. Journal tables are append-only. A correction is a new reversing entry, never an update.
- **Concurrency:** balance rows are locked with `SELECT ... FOR UPDATE`, always in ascending account ID order to avoid deadlocks.
- **Money type:** `BigDecimal` in Java and `NUMERIC(19,2)` plus a currency code in PostgreSQL. Never `double`.
- **Persistence:** Hibernate ORM 7, which ships with Spring Boot 4, does not reattach a detached entity to the persistence context. Changes go through an entity that is already managed, or through an explicit merge.

Main tables: `account`, `account_balance`, `hold`, `journal_entry`, `journal_line`, `limit_usage`, `outbox`, `processed_message`.

Invariants worth asserting in tests:

- For every journal entry, total debits equal total credits.
- `available = ledger_balance - held_amount`, and available never goes below zero.
- A payment ID has at most one hold and at most one posting.

### 3.5 integration-service

The anti-corruption layer between the bank and the outside world, built with Apache Camel.

```mermaid
flowchart LR
    cmd["Kafka: integration.commands"] --> router{"Route by rail"}
    router --> n["Canonical to ISO 8583<br/>TCP with length header"]
    router --> c["Canonical to pacs.008 XML<br/>AMQP request and reply"]
    router --> v["Canonical to signed JSON<br/>HTTPS plus callback"]
    n --> map["Map response code<br/>to canonical result"]
    c --> map
    v --> map
    map --> reply["Kafka: payment.saga-replies"]
```

| Rail | Transport | Format | What it teaches |
|------|-----------|--------|-----------------|
| Napas-sim | Persistent TCP socket | ISO 8583: `0200/0210` financial, `0420/0430` reversal, `0800/0810` sign-on and echo | Bitmaps, field packing, STAN / RRN correlation, response codes, reversals |
| Citad-sim | RabbitMQ | ISO 20022 XML: `pacs.008` transfer, `pacs.002` status report, `pacs.028` status request | XSD-generated classes, AMQP request-reply, dead-letter exchange |
| VNPay-sim | HTTPS | JSON with an HMAC-SHA512 signature, result delivered by callback | Signing and verifying, webhooks, a query API for unknown outcomes |

Camel patterns used: content-based router, message translator, canonical data model, correlation identifier, request-reply, idempotent consumer, dead letter channel, wire tap for audit.

The Citad rail uses RabbitMQ's request-reply pattern. `integration-service` publishes the `pacs.008` XML through Camel's Spring RabbitMQ component, with a `correlationId` and a reply queue. `switch-simulator` answers with `pacs.002` on that queue. A `pacs.028` status request uses the same pattern. Messages that cannot be routed, or that expire, land on a dead-letter exchange. The skill that carries over to IBM MQ is this shape: a durable queue, a correlation id, and a separate reply. The JMS API itself is not used.

Other responsibilities:

- **Rail selection** is a rule in this project: transfers under 500 million VND go to Napas-sim, larger ones go to Citad-sim, and wallet or bill payments go to VNPay-sim.
- **Resilience:** Resilience4j timeout, circuit breaker, and bulkhead per rail, so a slow switch cannot exhaust threads for the others.
- **Audit:** every outbound and inbound message is stored in `switch_message_log` with account numbers masked.
- **Unknown outcomes:** owns the inquiry and reversal logic for each rail. See section 4.3.

### 3.6 notification-service

Consumes `payment.events` and sends a mock email or SMS (Mailpit for email, a log line for SMS). It is deliberately simple: the point is to practise an idempotent consumer with retry topics and a dead letter topic.

### 3.7 switch-simulator

One Spring Boot app exposing all three rails. It has a small admin API to inject behaviour per rail: approve, decline with a given response code, delay, drop the response, or reply twice. The failure handling in section 4 can only be learned if failures can be produced on demand.

---

## 4. Outbound transfer saga

An **orchestrated** saga: `payment-service` holds the state and tells each participant what to do. Orchestration fits payments better than choreography because the whole flow is visible in one place and timeouts have a clear owner.

### 4.1 Happy path

All arrows between services are Kafka messages.

```mermaid
sequenceDiagram
    autonumber
    participant C as Client
    participant P as payment-service
    participant A as account-service
    participant I as integration-service
    participant S as Switch simulator
    participant N as notification-service

    C->>P: POST /payments/transfers with Idempotency-Key
    P->>P: Save payment and outbox row in one transaction
    P-->>C: 202 Accepted with paymentId
    P->>A: HoldFunds
    A->>A: Check limits, create hold
    A->>P: FundsHeld
    P->>I: SubmitTransfer
    I->>S: 0200 or pacs.008 or signed JSON
    S-->>I: Approved
    I->>P: TransferAccepted
    P->>A: CaptureHold
    A->>A: Post journal entry, close hold
    A->>P: HoldCaptured
    P->>N: PaymentCompleted
    N->>N: Send mock SMS
```

The journal entry for an outbound transfer debits the customer account and credits the switch clearing account.

### 4.2 Payment states

Each non-terminal state is named after what the saga is waiting for.

```mermaid
stateDiagram-v2
    [*] --> HOLDING_FUNDS
    HOLDING_FUNDS --> SUBMITTING: FundsHeld
    HOLDING_FUNDS --> FAILED: FundsHoldRejected
    SUBMITTING --> CAPTURING: TransferAccepted
    SUBMITTING --> RELEASING: TransferRejected
    SUBMITTING --> UNKNOWN: Timeout or no answer
    UNKNOWN --> CAPTURING: Inquiry confirms success
    UNKNOWN --> RELEASING: Inquiry confirms failure or reversal acknowledged
    UNKNOWN --> MANUAL_REVIEW: Retries exhausted
    CAPTURING --> COMPLETED: HoldCaptured
    RELEASING --> FAILED: HoldReleased
    COMPLETED --> [*]
    FAILED --> [*]
```

### 4.3 Steps, compensation, and the unknown outcome

| Step | Participant | Kind | On failure |
|------|-------------|------|------------|
| Create payment | payment-service | Compensatable | Mark `FAILED` |
| Hold funds | account-service | Compensatable | Nothing to undo; mark `FAILED` |
| Submit to switch | integration-service | **Pivot** | Rejected: release the hold. Unknown: see below |
| Capture hold and post ledger | account-service | Retriable | Retry until it succeeds. It must not fail for business reasons, because the money has already left |

The step that deserves the most attention is the pivot. When the switch does not answer in time, the bank does not know whether the money moved. Releasing the hold would risk giving the customer money that was already sent; capturing it would risk charging for a transfer that never happened. So the payment goes to `UNKNOWN`, the hold stays, and `integration-service` resolves it per rail:

- **ISO 8583:** send a reversal (`0420`), repeating until it is acknowledged, then report the transfer as failed.
- **ISO 20022:** send a status request (`pacs.028`) and act on the answer.
- **VNPay-sim:** call the query API, and also accept a late callback.

If the outcome is still unknown after the retry budget, the payment moves to `MANUAL_REVIEW` and stays held. Late and duplicate responses from the switch must be handled without changing a payment that has already reached a terminal state.

### 4.4 Reliable messaging

Kafka gives at-least-once delivery, so the design makes duplicates harmless instead of trying to prevent them.

- **Transactional outbox:** a service writes its state change and the outgoing message to its own database in one transaction. A relay publishes outbox rows to Kafka. Start with a polling relay using `FOR UPDATE SKIP LOCKED`; replacing it with Debezium CDC is a good later exercise.
- **Idempotent consumer:** each handler records the message ID in `processed_message` in the same transaction as its work, and skips IDs it has seen.
- **Natural idempotency as a second line:** a unique constraint on `hold.payment_id` and `journal_entry.payment_id`.
- **Ordering:** the Kafka message key is the payment ID, so all messages for one payment stay in order on one partition.
- **Poison messages:** non-blocking retry topics with backoff, then a dead letter topic.

### 4.5 Topics

| Topic | Producer | Consumer | Messages |
|-------|----------|----------|----------|
| `account.commands` | payment-service | account-service | `HoldFunds`, `CaptureHold`, `ReleaseHold` |
| `integration.commands` | payment-service | integration-service | `SubmitTransfer`, `ResolveTransfer` |
| `payment.saga-replies` | account-service, integration-service | payment-service | `FundsHeld`, `FundsHoldRejected`, `HoldCaptured`, `HoldReleased`, `TransferAccepted`, `TransferRejected`, `TransferOutcomeUnknown` |
| `payment.events` | payment-service | notification-service, anyone | `PaymentCompleted`, `PaymentFailed` |

Messages are JSON in a common envelope: `messageId`, `type`, `version`, `occurredAt`, `correlationId`, `paymentId`, `payload`. In Java they are records under a sealed interface, so a `switch` over message types is checked by the compiler.

---

## 5. Monorepo layout

```
payment-flow/
├── pom.xml                      # parent POM: versions, plugins, module list
├── common/
│   ├── common-core/             # ApiResponse, ErrorCode, base exceptions. Plain Java
│   ├── common-web/              # exception handler, correlation ID, Jackson 3 defaults
│   ├── common-security/         # resource server defaults, current user, service tokens
│   ├── common-messaging/        # envelope, outbox, idempotent consumer, Kafka defaults
│   ├── common-contracts/        # command, reply, and event records
│   └── common-test/             # Testcontainers setup, token helpers, fixtures
├── services/
│   ├── api-gateway/
│   ├── identity-service/
│   ├── payment-service/
│   ├── account-service/
│   ├── integration-service/
│   └── notification-service/
├── simulators/
│   └── switch-simulator/
├── infra/
│   ├── docker-compose.yml       # Postgres, Kafka (KRaft), Redis, RabbitMQ, Mailpit
│   └── observability/           # Prometheus, Grafana, Tempo config
├── load-tests/                  # k6 scripts
├── docs/                        # context for humans and for AI sessions. See docs/README.md
│   ├── README.md                # status board, the file to update by hand
│   ├── constitution.md
│   ├── glossary.md
│   ├── architecture/
│   ├── adr/
│   └── specs/
└── .gitlab-ci.yml
```

Rules that keep the monorepo from turning into a distributed monolith:

- Common modules contain contracts and technical plumbing only. No domain logic, no shared entities.
- A service never depends on another service's module.
- Each service builds its own Docker image and owns its own Flyway migrations.

### Common modules

The goal is that a new service gets the response format, error handling, security, and messaging plumbing by adding dependencies, not by copying classes.

| Module | Contents | Used by |
|--------|----------|---------|
| `common-core` | `ApiResponse`, `ErrorCode`, `BusinessException` and its subclasses, paging model. Plain Java, no Spring | Every service, including the gateway |
| `common-web` | Global exception handler, validation error mapping, correlation ID bound as a `ScopedValue` and copied into the logging MDC, Jackson 3 `JsonMapper` defaults, OpenAPI defaults | Every Spring MVC service |
| `common-security` | Resource server defaults (key set, issuer, audience), claim-to-authority mapping, `CurrentUser` accessor, a `RestClient` interceptor that obtains and caches a client-credentials token, masking helpers | Every Spring MVC service |
| `common-messaging` | Message envelope, outbox table and relay, idempotent consumer, Kafka defaults, correlation ID propagation | payment, account, integration, notification |
| `common-contracts` | Command, reply, and event records | The same four |
| `common-test` | Testcontainers setup, helpers that mint test tokens, fixtures | Test scope everywhere |

It is several small modules rather than one `common` jar on purpose. A single jar would pull JPA and Kafka into services that use neither, such as the gateway, and every change to it would rebuild everything.

How the modules are built:

- Each one is a Spring Boot auto-configuration. A service adds the dependency and gets working defaults with no `@Import` or component scan.
- Every bean is declared with `@ConditionalOnMissingBean` and can be switched off by a property, so a service can override one piece without forking the module.
- Code moves into a common module when a second service needs it, not before.
- REST request and response DTOs stay in the service that owns the API. Only Kafka message contracts are shared.

**API response format**

Every REST endpoint returns the same envelope.

```json
{
  "code": "SUCCESS",
  "message": "OK",
  "data": { "paymentId": "0b9f6c1e", "status": "HOLDING_FUNDS" },
  "correlationId": "c1a7e0d4",
  "timestamp": "2026-11-28T02:30:00Z"
}
```

```json
{
  "code": "VALIDATION_FAILED",
  "message": "Request is invalid",
  "errors": [
    { "field": "amount", "message": "must be greater than 0" }
  ],
  "correlationId": "c1a7e0d4",
  "timestamp": "2026-11-28T02:30:00Z"
}
```

- The HTTP status carries the category (400, 401, 403, 404, 409, 422, 500) and `code` carries the exact reason. An error is never returned with status 200.
- `ErrorCode` is an interface in `common-core` with a code, an HTTP status, and a default message. `common-core` defines only the generic codes. Each service has its own enum with a prefix: `PAYMENT_DUPLICATE_REQUEST`, `ACCOUNT_INSUFFICIENT_FUNDS`, `IDENTITY_ACCOUNT_LOCKED`.
- A service throws `BusinessException(errorCode)` from anywhere and the handler in `common-web` turns it into the envelope. Unexpected exceptions become `INTERNAL_ERROR` with no exception message or stack trace in the body.
- Controllers return `ApiResponse.ok(data)` explicitly. There is no advice that wraps return values automatically, because that breaks plain string bodies, actuator endpoints, and the generated OpenAPI schema.
- The OAuth2 protocol endpoints of `identity-service` are the exception. They keep the standard OAuth2 error format, because client libraries expect it.

### Inside each service

Hexagonal layout, enforced with ArchUnit tests:

```
payment-service/src/main/java/.../payment/
├── domain/        # aggregates, value objects, domain rules. No Spring, no JPA annotations leaking in
├── application/   # use cases, saga orchestrator, ports
├── adapter/
│   ├── in/        # REST controllers, Kafka listeners
│   └── out/       # JPA repositories, outbox publisher, REST clients
└── config/
```

---

## 6. Cross-cutting concerns

### Security

- OAuth2 / OIDC issued by `identity-service` (section 3.2). The gateway and every service are resource servers, configured through `common-security`.
- Users authenticate with authorization code and PKCE, services with client credentials.
- Roles and scopes for coarse access, ownership checks in the service for fine access.
- Message-level integrity towards partners: HMAC signature on the VNPay-sim rail, verified on callbacks.
- Account numbers masked in logs and in the message audit table.
- Secrets come from environment variables. Nothing sensitive in the repository.

### Resilience

- Timeouts on every outbound call. Circuit breaker and bulkhead per rail.
- Retries only where the operation is idempotent.
- The stuck-payment sweeper as the safety net for anything that falls through.

### Observability

- Structured JSON logs carrying `correlationId` and `paymentId`.
- Micrometer metrics to Prometheus, dashboards in Grafana: payments per second, latency per saga step, outcome by rail and response code, outbox lag, consumer lag.
- OpenTelemetry tracing propagated through HTTP and Kafka headers, so one payment is one trace across all services.

### Performance

Targets to aim for on a laptop, as something concrete to tune against:

- `POST /payments/transfers` p99 under 200 ms at 300 requests per second.
- End-to-end completion p95 under 2 s with a 100 ms simulated switch delay.
- Zero ledger invariant violations after a load test with injected failures.

Things to experiment with: virtual threads (`spring.threads.virtual.enabled`), compact object headers (`-XX:+UseCompactObjectHeaders`, a Java 25 option that is off by default), HikariCP pool sizing, Kafka producer batching and consumer concurrency, JPA batch inserts and N+1 checks, index design, lock contention on hot accounts.

### Testing

| Level | Tools | Focus |
|-------|-------|-------|
| Unit | JUnit 6, Mockito | Domain rules, saga transitions, ISO field mapping |
| Integration | Testcontainers (PostgreSQL, Kafka, Redis, RabbitMQ) | Repositories, outbox, idempotent consumers, Camel routes |
| Architecture | ArchUnit | Layer dependencies |
| End to end | Docker Compose plus the simulator's failure injection | Happy path, decline, timeout, duplicate, late response |
| Load | k6 | The performance targets above |

### CI/CD

GitLab CI pipeline (the same stages work in Jenkins or GitHub Actions): build, unit tests, integration tests, static analysis, Docker image build. Jobs are filtered by changed paths so a change in one service does not rebuild the others, with a change in `common/` triggering everything that depends on the changed module.

---

## 7. Decisions and build order

Decisions are recorded one per file in [../adr/README.md](../adr/README.md). The build is sliced into specs, and the status of each spec is the [status board](../README.md).

Identity is specified before the payment services, so every later service is secured from its first endpoint. The identity spec covers login, client credentials, and the key set. Lockout, key rotation, and the admin APIs are a separate later spec.

The account spec, the saga spec, and the failure-handling spec are where most of the payment-specific learning is. One rail done properly is worth more than three rails sketched.

---

## 8. Job description coverage

| Job description item | Where it is practised |
|----------------------|-----------------------|
| Java 17/21 and Spring Boot 3, as named in the job description | Practised on Java 25+ and Spring Boot 4: records, sealed types, pattern matching, virtual threads, scoped values. See the platform baseline |
| High load, low latency | Section 6 performance targets, [SPEC-09](../specs/09-observability-and-load.md) |
| Napas, Citad, VNPay integration | `integration-service` and `switch-simulator` |
| ISO 8583, ISO 20022, JSON / XML conversion | The three rails in section 3.5 |
| Apache Camel | `integration-service` routes |
| Kafka, event-driven architecture | Saga commands, replies, and events |
| IBM MQ / ActiveMQ | Citad-sim rail over RabbitMQ: durable queue, correlation id, reply queue, dead-letter exchange. The IBM MQ product and the JMS API are not used |
| Core banking (T24) | `account-service` as a stand-in: holds, postings, double entry |
| Hibernate / JPA | `payment-service`, `account-service` |
| Clean architecture, SOLID, DDD | Hexagonal layout, aggregates, ArchUnit |
| PostgreSQL, Flyway, Redis | PostgreSQL, Flyway Community, and Redis for cache and rate limiting |
| RESTful APIs with Spring MVC | Payment and account APIs |
| Maven, Git, CI/CD, Docker | Monorepo, pipeline, Compose |
| JUnit, Mockito | Section 6 testing. Spring Boot 4 brings JUnit 6, which runs the same Jupiter tests |
| Security | `identity-service`, `common-security`, resource servers, HMAC, masking |
| Microservices architecture | This document, plus the decisions in [../adr/README.md](../adr/README.md) |

Not run, because they need a license or a cloud account: IBM MQ, AWS SQS / SNS, Oracle, the Confluent Platform, T24, and SmartVista. The proprietary details of real switch specifications are not available either.
