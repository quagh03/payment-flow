# US-2.1 Build a success value

- Feature: [F2 Envelope](README.md)
- Design: [ApiResponse](../design.md#41-types)

As a developer, I want `ApiResponse.ok(data)` to fill `code`, `message`, `data`, `correlationId`, and `timestamp`, so that a controller returns one shape.

## Acceptance

- [ ] `code` is `SUCCESS` and `message` is `OK`. `errors` is null.
- [ ] `correlationId` is `Correlation.current()`, which is null when the scoped value is unbound.
- [ ] Inside `ScopedValue.where(Correlation.ID, "abc")`, `ok` copies `abc`.
- [ ] `timestamp` is a non-null `Instant`.
- [ ] A unit test in `common-core` shows each of these.
