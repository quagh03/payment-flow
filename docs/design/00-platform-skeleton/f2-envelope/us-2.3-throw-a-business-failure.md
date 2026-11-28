# US-2.3 Throw a business failure

- Feature: [F2 Envelope](README.md)
- Design: [ErrorCode and BusinessException](../design.md#41-types), [unit tests](../design.md#43-unit-tests)

As a developer, I want to throw `BusinessException(errorCode)` from service code, so that a failure carries a stable code and optional field errors without a free-text client message.

## Acceptance

- [ ] `ErrorCode` is an interface in `dev.paymentflow.common.error` with `code()`, `httpStatus()` as an `int`, and `defaultMessage()`. It is not sealed. A service enum in another jar can implement it.
- [ ] `BusinessException` is a `RuntimeException` and is not final. `getMessage()` is `errorCode.code()`. It keeps the error code and a copied error list. `getErrorCode()` and `getErrors()` are the accessors.
- [ ] A one-argument constructor uses an empty error list. The two-argument constructor copies with `List.copyOf`. A null list or a null element fails in the constructor. `getErrors()` is unmodifiable.
- [ ] No constructor takes a free-text client message or a `Throwable` cause. The JSON sentence stays `errorCode.defaultMessage()`, chosen later by the handler.
- [ ] `BusinessExceptionTest` shows the message, the one-argument empty list, and that mutating the input list after construction leaves `getErrors()` unchanged.
- [ ] `common-core` has no Spring dependency. The enforcer rule fails `./mvnw verify` if `org.springframework` or `org.springframework.boot` appears, including transitively and in test scope.
