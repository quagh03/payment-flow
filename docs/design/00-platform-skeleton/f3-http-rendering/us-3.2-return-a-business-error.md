# US-3.2 Return a business error

- Feature: [F3 HTTP rendering](README.md)
- Design: [exception handler](../design.md#52-exception-handler)

As an API client, I want a thrown `BusinessException` to come back as that code's HTTP status and a body with `code` and `errors`, so that a failure is never HTTP 200.

## Acceptance

- [x] `GET /it/business` is 422.
- [x] Body `code` is `TEST_UNPROCESSABLE` and `message` is `Cannot be processed`. `errors[0].field` is `amount` and `errors[0].message` is `must be greater than 0`. There is no `data` field.
- [x] The handler builds the body only through `ApiResponse.fail`. The status on the `ResponseEntity` is `errorCode.httpStatus()`.
- [x] The log contains `Business failure TEST_UNPROCESSABLE` and does not contain `BusinessException`. The warn call passes the code and does not pass the throwable.
- [x] A subclass of `BusinessException` is handled by the same method. The handler does not unwrap a nested cause.
