# US-4.1 Reject a call without a token

- Feature: [F4 Gateway](README.md)
- Design: [gateway](../design.md#8-gateway)

As the gateway, I want an application call without a bearer token to stop at the edge, so that an anonymous client never reaches a service.

## Acceptance

- [ ] `GET /api/v1/users/me` with no token is 401. The body is the envelope, `code` `UNAUTHORIZED`, `message` `Authentication is required`, `errors` an empty array.
- [ ] `GET /oauth2/token`, `GET /oauth2/jwks`, `GET /.well-known/openid-configuration`, and `GET /login` are not rejected for a missing token.
- [ ] `GET /userinfo` with no token is 401.
- [ ] A valid user token with `payments:read` is forwarded to the identity URI. The upstream receives the bearer token.
- [ ] A proxied OAuth2 body is unchanged. `error` `invalid_client` reaches the client, and the body has no envelope `code`.
