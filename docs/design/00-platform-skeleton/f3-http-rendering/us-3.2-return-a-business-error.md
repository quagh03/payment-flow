# US-3.2 Return a business error

- Feature: [F3 HTTP rendering](README.md)
- Design: [exception handler](../design.md#52-exception-handler)

As an API client, I want a thrown `BusinessException` to come back as that code's HTTP status and a body with `code` and `errors`, so that a failure is never HTTP 200.

## Acceptance

- [ ] `GET /it/business` is 422.
- [ ] Body `code` is `TEST_UNPROCESSABLE`. `errors` contains the field error from the exception. There is no `data` field.
- [ ] The handler builds the body only through `ApiResponse.fail`.
- [ ] The exception is logged at warn with the code and no stack.
