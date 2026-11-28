# SPEC-01 Identity and gateway

- Status: draft
- Depends on: SPEC-00
- Decisions: [0002](../adr/0002-identity-service.md), [0003](../adr/0003-path-versioning.md), [0005](../adr/0005-common-modules.md)
- Context: [identity-service and the gateway](../architecture/overview.md)

## Intent

A caller can log in and receive a token, a service can obtain its own token, and the gateway rejects anonymous calls to application APIs. Later services will trust this instead of adding security afterwards.

## Out of scope

- Lockout, key rotation, the admin APIs, and a logout denylist. Those are SPEC-10.
- Any payment or account behavior. The gateway may route to services that do not exist yet; only the identity routes must work.
- Kafka authentication.

## Behavior

### Scenario: a user logs in

A seeded user completes authorization code with PKCE against `identity-service`. The access token is a JWT signed with RS256, lifetime about 10 minutes, and it carries `sub`, `customer_id`, `roles`, and `scope`. A confidential client also receives a refresh token. The refresh token is opaque, stored server-side, and replaced on every use.

The user's scopes are the intersection of the client's allowed scopes and the user's roles. A public client cannot be granted `identity:admin`. A service scope such as `integration:inquiry` is not granted to a user.

### Scenario: a service authenticates

`payment-service`, registered as a confidential client, calls the token endpoint with client credentials and receives an access token whose `sub` is the client id. The token has no `customer_id`.

### Scenario: keys are published

`/oauth2/jwks` returns the public key with a `kid`. A resource server validates a token with that key set and does not call `identity-service` on each request. The issuer in the token is the public URL. The key set URL used by services is the internal one.

### Scenario: the gateway enforces the edge

A call to an application route without a bearer token is rejected. A call with a valid token and the required scope is routed. A call with a valid token and the wrong scope is rejected. `/oauth2/**` and the documented public identity endpoints stay anonymous. The login and token endpoints have a stricter rate limit than the other routes. A missing `X-Correlation-Id` is generated.

### Scenario: passwords are stored hashed

A seeded password is stored with `DelegatingPasswordEncoder` using Argon2 or BCrypt. The seed user can log in. The plaintext password is not in the database and not in the repository.

## Acceptance

### Required

- [ ] Authorization code with PKCE works in Postman against the seeded user and the `postman` client.
- [ ] Client credentials returns a service token without user claims.
- [ ] A resource server test accepts a token signed by the published key and rejects a token signed by another key.
- [ ] Refresh tokens rotate, and the previous value no longer works.
- [ ] The gateway returns 401 without a token and 403 with the wrong scope, and it rate-limits the token endpoint.
- [ ] `common-security` supplies the resource-server defaults, scope mapping, and a `CurrentUser` accessor. A service test uses it without copying the security config.
- [ ] OAuth2 protocol errors use the OAuth2 error body. `GET /api/v1/users/me` uses the common envelope.
- [ ] Seed data creates a user, a `customer_id`, and the three clients named in the architecture (`mobile-app`, `backoffice-web`, `postman`).

### Deferred

- [ ] Account lockout, key rotation, admin CRUD, and a revocation denylist. SPEC-10.

## Touch

- `services/identity-service`
- `services/api-gateway`
- `common/common-security`
- Keycloak is not added. Compose does not gain an identity container.
