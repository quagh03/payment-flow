# US-3.1 Return the success envelope

- Feature: [F3 HTTP rendering](README.md)
- Design: [request flow and tests](../design.md#6-tests-in-common-web)

As an API client, I want a controller that returns `ApiResponse.ok(data)` to respond HTTP 200 with `code`, `message`, `data`, `correlationId`, and `timestamp`, so that I can parse every successful call the same way.

## Acceptance

- [ ] `GET /it/ok` is 200 and `application/json`. A charset on the content type still passes.
- [ ] The body has `code` `SUCCESS`, `message` `OK`, `data`, `correlationId`, and `timestamp`. There is no `errors` field.
- [ ] `data` is an `Echo` whose `correlationId` is `Correlation.current()` read inside the controller.
- [ ] `timestamp` matches `^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}(\.\d+)?Z$`.
- [ ] `ItApplication` does not `@Import` the auto-configuration and does not set `scanBasePackages`. The imports file is what loads the beans.
- [ ] Nulls are omitted by one `JsonMapperBuilderCustomizer`. The mapper is Boot's Jackson 3 `JsonMapper`. This slice does not replace it and does not register a `JavaTimeModule`.
