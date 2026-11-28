# ADR 0004 — Correlation id as a scoped value

- Status: accepted
- Date: 2026-11-28

## Decision

The correlation id for a request is bound as a Java 25 `ScopedValue` and copied into the logging MDC.

## Why

Scoped values are the virtual-thread-friendly way to pass a value down a call without a method parameter. Logging libraries still read the MDC, which is a thread local, so the copy is required.

## Consequences

This applies to the correlation id this project owns. Spring Security's context stays on its own thread local. Kafka and HTTP propagation of the id is specified in the messaging and gateway specs.
