# ADR 0005 — Small common modules

- Status: accepted
- Date: 2026-11-28

## Decision

Shared code is split into `common-core`, `common-web`, `common-security`, `common-messaging`, `common-contracts`, and `common-test`. Each is a Spring Boot auto-configuration, except `common-core`, which is plain Java. Beans are conditional so a service can replace one.

## Why

One shared jar would pull JPA and Kafka into services that use neither, and every change would rebuild every service. Copy-pasted helpers drift.

## Consequences

A class moves into `common` when a second service needs it. REST request and response types stay in the service that owns the API. Only Kafka message contracts are shared. The gateway uses `common-core` and its own error handler, because it is reactive and does not use `common-web`.
