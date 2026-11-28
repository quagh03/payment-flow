# US-2.2 Build a failure value

- Feature: [F2 Envelope](README.md)
- Design: [ApiResponse and CommonErrorCode](../design.md#41-types)

As a developer, I want `ApiResponse.fail(errorCode, errors)` to fill `code`, `message`, and `errors`, so that an error body uses the same record as a success.

## Acceptance

- [x] `code` and `message` come from the `ErrorCode`. `data` is null.
- [x] `errors` is a defensive copy of the list passed in, and an empty list stays an empty list.
- [x] `CommonErrorCode` defines `VALIDATION_FAILED` (400, "Request is invalid") and `INTERNAL_ERROR` (500, "An unexpected error occurred"). `code()` is the enum name.
- [x] A unit test covers `fail(CommonErrorCode.INTERNAL_ERROR, List.of())`.
