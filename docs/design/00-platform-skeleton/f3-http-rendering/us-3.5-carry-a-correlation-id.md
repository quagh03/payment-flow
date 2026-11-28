# US-3.5 Carry a correlation id

- Feature: [F3 HTTP rendering](README.md)
- Design: [correlation filter](../design.md#51-correlation-filter)

As an API client, I want each call to have one correlation id, so that I can quote the same value that is in the body and the logs.

## Acceptance

- [x] A request without `X-Correlation-Id` gets a UUID from `UUID.randomUUID().toString()`. The response header, body `correlationId`, `data.correlationId`, and the log are that same value.
- [x] A request that sends `abc-123` gets `abc-123` back in the header, the body, the value `Correlation.current()` returns inside the controller, and the log.
- [x] A header that is blank after `String.trim()`, longer than 128 UTF-16 code units, or containing an ISO control character is replaced with a new UUID. The response does not contain the rejected text. A trimmed value of length 128 is kept. Only the first header value is considered.
- [x] The id is bound with `ScopedValue.where(Correlation.ID, id)` for the servlet `REQUEST` dispatch and copied into the MDC under `correlationId`. A `finally` block removes the MDC entry when the request ends.
- [x] `GET /it/ok` logs the fixed message `it-ok`, which does not contain the id. The capture contains `it-ok` and the id, so the id came from the console pattern.
- [x] `CorrelationLoggingEnvironmentPostProcessor` adds a last-ranked property `logging.pattern.correlation=[%X{correlationId:-}] `, including the trailing space. A value the application sets wins.
- [x] The filter sets the response header before the chain and does not wrap the request. Callers read `Correlation.current()`.
- [x] `paymentflow.web.enabled=false` creates no `CorrelationFilter`, `ApiExceptionHandler`, or `JsonMapperBuilderCustomizer`. An application that declares its own `CorrelationFilter` gets that bean and not a second one.
