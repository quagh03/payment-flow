# ADR 0010 — Limits in PostgreSQL, Redis for disposable data

- Status: accepted
- Date: 2026-11-28

## Decision

Transfer limits are checked and updated in PostgreSQL, in the same transaction as the hold. Redis is used for the rate limiter, the idempotency fast path, and the name-inquiry cache.

## Why

A limit check that can disagree with the hold is a correctness bug. Losing a cache entry is not.

## Consequences

The idempotency guarantee is the unique constraint on `(customer_id, idempotency_key)`. Redis only makes the repeat faster.
