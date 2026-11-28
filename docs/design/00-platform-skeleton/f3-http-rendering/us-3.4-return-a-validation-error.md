# US-3.4 Return a validation error

- Feature: [F3 HTTP rendering](README.md)
- Design: [exception handler](../design.md#52-exception-handler)

As an API client, I want an invalid field to come back as HTTP 400 and `VALIDATION_FAILED`, so that I can see which field failed.

## Acceptance

- [x] `POST /it/validate` with `{}` and `Content-Type: application/json` is 400. `code` is `VALIDATION_FAILED`, `message` is `Request is invalid`, and `errors` contains field `amount`. The body is `@Valid @RequestBody ValidateBody` with `@NotNull` on `amount`. `ItController` is not `@Validated`, so this is a `MethodArgumentNotValidException`.
- [x] `GET /it/param` with no query string is 400, `code` `VALIDATION_FAILED`, and `errors` contains field `amount`. The mapping is on `ItValidatedController`: `@RequestParam(name = "amount", required = false) @NotNull String amount`. `required = false` is what lets the null reach method validation.
- [x] `GET /it/constraint` is 400, `code` `VALIDATION_FAILED`, and `errors` is non-empty. The controller validates a bean with the default validator and throws `ConstraintViolationException`.
- [x] A field error uses the property path as `field` and `defaultMessage` as `message`. The rejected value is not copied into the body. A null `defaultMessage` falls back to the constraint code. A cross-parameter violation has a null `field`.
