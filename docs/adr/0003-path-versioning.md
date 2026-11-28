# ADR 0003 — Path versioning

- Status: accepted
- Date: 2026-11-28

## Decision

HTTP APIs are versioned with a path prefix, `/api/v1`.

## Why

The prefix is visible in Postman and in k6 scripts. Spring Framework 7 can version by header or media type, and that can be revisited later.

## Consequences

OAuth2 protocol endpoints keep their standard paths (`/oauth2/token`, `/oauth2/jwks`, and the others). They are not under `/api/v1`.
