# US-2.2 Issue a service token

- Feature: [F2 Tokens](README.md)
- Design: [scope intersection](../design.md#61-scope-intersection)

As `payment-service`, I want a client-credentials token, so that I can call another service without a user attached to the call.

## Acceptance

- [ ] `POST /oauth2/token` with `grant_type=client_credentials` and basic auth for `payment-service` returns an access token whose `sub` is `payment-service`.
- [ ] The token has scope `integration:inquiry`. It has no `customer_id` claim and no `roles` claim.
- [ ] A wrong client secret returns 401 with an OAuth2 body whose `error` is `invalid_client`. The body has no envelope `code` and no `correlationId`.
