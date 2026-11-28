# ADR 0007 — Accounts and ledger in one service

- Status: accepted
- Date: 2026-11-28

## Decision

Balances, holds, limits, and the double-entry ledger live in `account-service`. The saga still has separate hold, capture, and release steps.

## Why

The balance and the journal entry change in one database transaction. Splitting them would put a distributed transaction at the most sensitive point of the system.

## Consequences

`account-service` is the stand-in for a core banking system. It owns customer accounts and internal accounts such as the clearing account per rail.
