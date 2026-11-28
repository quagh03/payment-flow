# US-2.3 Throw a business failure

- Feature: [F2 Envelope](README.md)
- Design: [ErrorCode and BusinessException](../design.md#41-types)

As a developer, I want to throw `BusinessException(errorCode)` from service code, so that a failure carries a stable code and optional field errors without a free-text client message.

## Acceptance

- [ ] `ErrorCode` is an interface with `code()`, `httpStatus()` as an `int`, and `defaultMessage()`.
- [ ] `BusinessException` is a `RuntimeException`. Its message is the code. It keeps the error code and a copied error list.
- [ ] A one-argument constructor uses an empty error list.
- [ ] `common-core` has no Spring dependency. The enforcer rule fails `./mvnw verify` if `org.springframework` or `org.springframework.boot` appears.
