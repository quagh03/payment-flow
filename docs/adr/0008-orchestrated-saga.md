# ADR 0008 — Hand-written orchestrated saga

- Status: accepted
- Date: 2026-11-28

## Decision

`payment-service` orchestrates the outbound transfer. The state machine is written by hand. There is no saga framework.

## Why

The whole flow, including who owns a timeout, is visible in one place. A framework would hide the mechanics this project exists to learn. Choreography would spread that ownership across consumers.

## Consequences

Participants reply on `payment.saga-replies`. They do not decide the next step. The state names say what the saga is waiting for (`HOLDING_FUNDS`, `SUBMITTING`, `UNKNOWN`, and the rest in the architecture).
