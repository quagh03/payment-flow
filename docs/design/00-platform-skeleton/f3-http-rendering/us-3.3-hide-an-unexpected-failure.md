# US-3.3 Hide an unexpected failure

- Feature: [F3 HTTP rendering](README.md)
- Design: [exception handler](../design.md#52-exception-handler)

As an API client, I want an unexpected exception to come back as HTTP 500 and `INTERNAL_ERROR`, so that the response has no exception message and no stack trace.

## Acceptance

- [ ] `GET /it/boom` is 500. Body `code` is `INTERNAL_ERROR`, `message` is `An unexpected error occurred`, and `errors` is an empty list.
- [ ] The body does not contain `swordfish` and does not contain `IllegalStateException`.
- [ ] The log contains `swordfish`, `IllegalStateException`, and the correlation id. The error log is `Unhandled exception` with the throwable.
- [ ] The handler does not unwrap causes. A `BusinessException` nested inside another exception takes this path.
- [ ] These exceptions have no handler of their own and take this path: `ResponseStatusException` (other than `HandlerMethodValidationException`), `HttpMessageNotReadableException`, `HttpRequestMethodNotSupportedException`, `HttpMediaTypeNotSupportedException`, `MissingServletRequestParameterException`, `NoHandlerFoundException`, and `NoResourceFoundException`.
