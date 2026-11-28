# F3. HTTP rendering

`common-web` turns the envelope into HTTP. A service gets it by adding the dependency. `AutoConfiguration.imports` loads `CommonWebAutoConfiguration`. The service does not `@Import` it and does not component-scan `dev.paymentflow`.

The test application is `dev.paymentflow.common.web.it`, so component scan does not see the auto-configuration package. `ItController` has no `@Validated`. `ItValidatedController` is a second controller, so a `@Valid` body and a method constraint raise different exceptions.

`paymentflow.web.enabled=false` skips the auto-configuration. Each bean is created only when the application does not declare its own of that type.

- Depends on: [F2](../f2-envelope/README.md)
- Spec scenario: success envelope, error envelope, correlation id
- Design: [common-web](../design.md#5-common-web), [tests](../design.md#6-tests-in-common-web)

## Stories

- [US-3.1 Return the success envelope](us-3.1-return-the-success-envelope.md)
- [US-3.2 Return a business error](us-3.2-return-a-business-error.md)
- [US-3.3 Hide an unexpected failure](us-3.3-hide-an-unexpected-failure.md)
- [US-3.4 Return a validation error](us-3.4-return-a-validation-error.md)
- [US-3.5 Carry a correlation id](us-3.5-carry-a-correlation-id.md)
