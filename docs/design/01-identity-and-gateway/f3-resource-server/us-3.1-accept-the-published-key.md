# US-3.1 Accept the published key

- Feature: [F3 Resource server](README.md)
- Design: [common-security](../design.md#7-common-security), [tests](../design.md#9-tests)

As a resource server, I want a token signed by the published key to be accepted and a token signed by another key to be rejected, so that I do not share a private key with identity-service.

## Acceptance

- [ ] The test application declares no `SecurityFilterChain`, no `JwtDecoder`, and no `scanBasePackages`. `AutoConfiguration.imports` loads `CommonSecurityAutoConfiguration`.
- [ ] `issuer-uri` is `http://gateway.test`, which the test does not open. `jwk-set-uri` is a local server that returns the public key.
- [ ] A token signed by that key, with `iss` `http://gateway.test`, is accepted. A second accepted call does not fetch the key set again.
- [ ] A token signed by a different RSA key, with the same claims and the same `iss`, is 401.
