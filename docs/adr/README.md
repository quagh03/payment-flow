# Decisions

One decision per file. Status is `accepted` unless a later decision replaces it. Specs link here instead of repeating the reasoning.

| ADR | Decision |
|-----|----------|
| [0001](0001-java-25-spring-boot-4.md) | Java 25+ and Spring Boot 4 |
| [0002](0002-identity-service.md) | Our own identity service, on Spring Security's authorization server |
| [0003](0003-path-versioning.md) | Version APIs with a `/api/v1` path prefix |
| [0004](0004-correlation-scoped-value.md) | Correlation id is a `ScopedValue` |
| [0005](0005-common-modules.md) | Several small `common-*` modules |
| [0006](0006-api-envelope.md) | One JSON envelope for success and error |
| [0007](0007-account-and-ledger-together.md) | Accounts and the ledger live in one service |
| [0008](0008-orchestrated-saga.md) | Hand-written orchestrated saga |
| [0009](0009-outbox-and-idempotency.md) | Transactional outbox and idempotent consumers |
| [0010](0010-limits-in-postgres.md) | Limits in PostgreSQL, Redis only where loss is harmless |
| [0011](0011-rabbitmq-for-citad.md) | Citad rail talks AMQP to RabbitMQ |
| [0012](0012-jpos.md) | ISO 8583 via jPOS |
| [0013](0013-maven.md) | Maven multi-module |
| [0014](0014-flyway-community.md) | Flyway Community for migrations |
| [0015](0015-no-discovery-or-config-server.md) | No service discovery and no config server |
| [0016](0016-local-open-tools.md) | Run locally, with free tools, Redis in Docker |
