# ADR 0014 — Flyway Community

- Status: accepted
- Date: 2026-11-28

## Decision

Schema changes are versioned SQL migrations run by Flyway Community.

## Why

The community edition is Apache-licensed and enough for plain SQL. Teams-only features, such as undo migrations, are left unused.

## Consequences

A bad migration is fixed by a new migration. History is not rewritten.
