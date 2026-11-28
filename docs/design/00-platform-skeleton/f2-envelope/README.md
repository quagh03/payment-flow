# F2. Envelope

`common-core` is the response contract. It is plain Java, so the gateway can use it later. The compile classpath is the JDK. The records carry no Jackson annotations. Serialization belongs to `common-web`.

`ApiResponse` and `ApiError` live in `dev.paymentflow.common.api`. `ErrorCode`, `CommonErrorCode`, and `BusinessException` live in `dev.paymentflow.common.error`.

- Depends on: [F1](../f1-reactor/README.md)
- Spec scenario: success and error shapes, without HTTP
- Design: [common-core](../design.md#4-common-core)

## Stories

- [US-2.1 Build a success value](us-2.1-build-a-success-value.md)
- [US-2.2 Build a failure value](us-2.2-build-a-failure-value.md)
- [US-2.3 Throw a business failure](us-2.3-throw-a-business-failure.md)
