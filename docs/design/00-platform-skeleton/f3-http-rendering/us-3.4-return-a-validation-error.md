# US-3.4 Return a validation error

- Feature: [F3 HTTP rendering](README.md)
- Design: [exception handler](../design.md#52-exception-handler)

As an API client, I want an invalid request body to come back as HTTP 400 and `VALIDATION_FAILED`, so that I can see which field failed.

## Acceptance

- [ ] `POST /it/validate` with `{}` is 400.
- [ ] Body `code` is `VALIDATION_FAILED` and `errors` contains `amount`.
- [ ] `MethodArgumentNotValidException`, `HandlerMethodValidationException`, and `ConstraintViolationException` all map to this code.
