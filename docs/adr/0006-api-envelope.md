# ADR 0006 — API response envelope

- Status: accepted
- Date: 2026-11-28

## Decision

Every application endpoint returns one JSON shape: `code`, `message`, `data` or `errors`, `correlationId`, `timestamp`. The HTTP status still carries the category. Controllers return `ApiResponse.ok(data)` themselves. There is no advice that wraps arbitrary return values.

## Why

Clients parse one shape. Wrapping return values automatically breaks string bodies, actuator endpoints, and the generated OpenAPI schema. Spring's `ProblemDetail` covers errors only.

## Consequences

An error is never returned with status 200. Unexpected exceptions become `INTERNAL_ERROR` with no exception text in the body. OAuth2 protocol endpoints keep the OAuth2 error format. Error codes are per service, with a prefix (`PAYMENT_`, `ACCOUNT_`, `IDENTITY_`).
