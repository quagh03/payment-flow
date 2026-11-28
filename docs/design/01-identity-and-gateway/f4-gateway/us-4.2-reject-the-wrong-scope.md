# US-4.2 Reject the wrong scope

- Feature: [F4 Gateway](README.md)
- Design: [gateway](../design.md#8-gateway)

As the gateway, I want a valid token with the wrong scope to be rejected before the proxy, so that a service token cannot call a user route.

## Acceptance

- [ ] A token whose only scope is `integration:inquiry` receives 403 on `GET /api/v1/users/me`. The body is the envelope, `code` `FORBIDDEN`, `message` `Access is denied`. The upstream sees no request.
- [ ] `GET /api/v1/accounts` with only `payments:read` is 403, and the account URI is not called.
- [ ] Authorities come from `ScopeRoleJwtConverter` in `common-security`. The gateway does not declare a second copy of the mapping.
- [ ] Routes exist for `/api/v1/payments/**` and `/api/v1/accounts/**`. No payment or account process is started.
