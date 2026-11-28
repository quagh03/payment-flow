# ADR 0009 — Outbox and idempotent consumers

- Status: accepted
- Date: 2026-11-28

## Decision

A service writes its state change and the outgoing message to its own database in one transaction. A polling relay publishes outbox rows with `FOR UPDATE SKIP LOCKED`. Consumers store the message id in `processed_message` in the same transaction as their work. The Kafka key is the payment id.

## Why

Kafka delivers at least once. Making a duplicate harmless is reliable. The pattern works with any broker and does not depend on Kafka transactions.

## Consequences

Unique constraints on `hold.payment_id` and `journal_entry.payment_id` are a second line of defence. Poison messages go to retry topics, then a dead letter topic. Replacing the polling relay with Debezium is a later exercise, not part of the first messaging spec.
