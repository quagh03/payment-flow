# US-3.2 Map scopes and read the user

- Feature: [F3 Resource server](README.md)
- Design: [common-security](../design.md#7-common-security)

As a service developer, I want scopes and roles turned into authorities, and the caller available through `CurrentUser`, so that I do not copy the security configuration into the service.

## Acceptance

- [ ] A scope `payments:read` becomes `SCOPE_payments:read`. A role `CUSTOMER` becomes `ROLE_CUSTOMER`.
- [ ] `@PreAuthorize("hasAuthority('SCOPE_payments:read')")` allows that token and returns 403 for a token whose only scope is `integration:inquiry`. The test controller does not declare its own filter chain.
- [ ] `CurrentUser.customerId()` returns the `customer_id` claim. When the claim is absent, it returns null. `userId()` returns `sub`.
- [ ] `paymentflow.security.enabled=false` skips the auto-configuration. A service that declares its own `SecurityFilterChain` does not get a second one.
