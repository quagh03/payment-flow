# US-2.1 Log in with authorization code

- Feature: [F2 Tokens](README.md)
- Design: [scope intersection](../design.md#61-scope-intersection), [authorization server](../design.md#62-authorization-server)

As a bank customer, I want to sign in with authorization code and PKCE, so that I receive an access token that carries only the scopes my client and my roles share.

## Acceptance

- [ ] `POST /oauth2/token` after authorization code and S256 PKCE, as `customer` through `postman`, returns a JWT access token and no refresh token.
- [ ] The token has `sub` of the customer user id, `customer_id` of the seeded customer, `roles` containing `CUSTOMER`, and `scope` containing `payments:read`, `payments:write`, and `accounts:read`.
- [ ] `iss` is `http://localhost:8080`. `exp - iat` is 600. The header `kid` is `identity-1` and `alg` is `RS256`.
- [ ] An `admin` signing in through `postman` and requesting `identity:admin` receives `invalid_scope`. Requesting only `payments:read` returns that scope and does not return `identity:admin`.
- [ ] `ScopeGrant.forUser` drops any scope the user's roles do not grant, and drops a scope whose name starts with `integration:`.
- [ ] Postman can run the same `postman` client flow against `http://localhost:8080` with the seeded `customer` user. The password is `IDENTITY_SEED_PASSWORD`.
