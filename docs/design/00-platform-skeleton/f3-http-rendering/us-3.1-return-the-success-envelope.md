# US-3.1 Return the success envelope

- Feature: [F3 HTTP rendering](README.md)
- Design: [request flow and tests](../design.md#6-tests-in-common-web)

As an API client, I want a controller that returns `ApiResponse.ok(data)` to respond HTTP 200 with `code`, `message`, `data`, `correlationId`, and `timestamp`, so that I can parse every successful call the same way.

## Acceptance

- [ ] `GET /it/ok` is 200.
- [ ] The body has those five fields. `code` is `SUCCESS`. There is no `errors` field.
- [ ] `timestamp` is an ISO-8601 UTC instant.
- [ ] The test application does not `@Import` the auto-configuration. The imports file loads it.
