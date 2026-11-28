# US-4.4 Carry a correlation id

- Feature: [F4 Gateway](README.md)
- Design: [correlation](../design.md#81-correlation)

As an API client, I want the gateway to supply `X-Correlation-Id` when I omit it, so that a rejected call still has an id I can quote.

## Acceptance

- [ ] A request with no `X-Correlation-Id` gets a UUID from `UUID.randomUUID().toString()` on the response, and the same value in the 401 envelope.
- [ ] A blank header, a header longer than 128 UTF-16 code units, or a header with an ISO control character is replaced. The response does not contain the rejected text. A trimmed value of length 128 is kept.
- [ ] The resolved id is the value forwarded upstream. A rejected inbound value is not forwarded.
- [ ] The gateway builds `ApiResponse.fail` inside `ScopedValue.where(Correlation.ID, id)`. It does not depend on `common-web`.
