# ADR 0011 — RabbitMQ for the Citad rail

- Status: accepted
- Date: 2026-11-28

## Decision

The Citad simulator receives ISO 20022 XML over RabbitMQ. `integration-service` publishes with a correlation id and a reply queue. Unroutable or expired messages go to a dead-letter exchange.

## Why

IBM MQ needs a license. RabbitMQ is free to run locally and has first-class Spring support. The transferable skill is a durable queue, a correlation id, and a separate reply.

## Consequences

The JMS API is not used. Kafka remains the broker between our own services. RabbitMQ is only the Citad transport.
