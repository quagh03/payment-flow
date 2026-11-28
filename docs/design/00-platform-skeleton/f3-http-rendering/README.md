# F3. HTTP rendering

`common-web` turns the envelope into HTTP. A service gets it by adding the dependency.

- Depends on: [F2](../f2-envelope/README.md)
- Spec scenario: success envelope, error envelope, correlation id
- Design: [common-web](../design.md#5-common-web)

## Stories

- [US-3.1 Return the success envelope](us-3.1-return-the-success-envelope.md)
- [US-3.2 Return a business error](us-3.2-return-a-business-error.md)
- [US-3.3 Hide an unexpected failure](us-3.3-hide-an-unexpected-failure.md)
- [US-3.4 Return a validation error](us-3.4-return-a-validation-error.md)
- [US-3.5 Carry a correlation id](us-3.5-carry-a-correlation-id.md)
