# US-2.3 Publish the signing key

- Feature: [F2 Tokens](README.md)
- Design: [signing key](../design.md#63-signing-key)

As a resource server, I want the public key at `/oauth2/jwks` with a `kid`, so that I can check a signature without asking identity-service to decode the token.

## Acceptance

- [ ] `GET /oauth2/jwks` returns 200. `keys[0]` has `kid` `identity-1`, `kty` `RSA`, and `alg` `RS256`.
- [ ] The body does not contain the private exponent. A check for `"d"` fails, and the PEM is not in the body.
- [ ] The signing key is loaded from `IDENTITY_SIGNING_KEY_PATH`. The file is a PKCS#8 RSA PEM of at least 2048 bits. A missing file fails startup.
- [ ] `/.well-known/openid-configuration` is served. `POST /connect/register` is 404.
