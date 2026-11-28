# US-3.5 Carry a correlation id

- Feature: [F3 HTTP rendering](README.md)
- Design: [correlation filter](../design.md#51-correlation-filter)

As an API client, I want each call to have one correlation id, so that I can quote the same value that is in the body and the logs.

## Acceptance

- [ ] A request without `X-Correlation-Id` gets a UUID. The response header, the body, the value the controller reads from `Correlation.current()`, and the log line are that same UUID.
- [ ] A request that sends `abc-123` gets `abc-123` back in the header, the body, the controller, and the log.
- [ ] A blank header, a value longer than 128 characters, or a value with a control character is replaced with a generated UUID.
- [ ] The id is bound as a `ScopedValue` for the request and copied into the MDC under `correlationId`. The MDC entry is removed when the request ends.
- [ ] `paymentflow.web.enabled=false` switches the auto-configuration off. Each bean is created only when the application does not define its own.
