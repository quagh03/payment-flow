# US-2.4 Rotate the refresh token

- Feature: [F2 Tokens](README.md)
- Design: [seed, passwords, and clients](../design.md#5-seed-passwords-and-clients)

As a confidential client, I want a new refresh token each time I use one, so that a stolen previous value stops working.

## Acceptance

- [ ] Authorization code as `admin` through `backoffice-web` returns an access token and a refresh token. The client authenticates with `client_secret_basic`.
- [ ] `reuseRefreshTokens` is false. The refresh token lives 24 hours. The access token lives 10 minutes.
- [ ] Sending the refresh token returns a different refresh token. Sending the previous value returns 400 and OAuth2 `error` `invalid_grant`.
- [ ] The refresh token is stored in `oauth2_authorization`. It is not a JWT.
