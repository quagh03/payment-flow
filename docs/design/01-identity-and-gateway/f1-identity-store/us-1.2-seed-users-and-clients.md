# US-1.2 Seed users and clients

- Feature: [F1 Identity store](README.md)
- Design: [seed, passwords, and clients](../design.md#5-seed-passwords-and-clients)

As an operator of the local stack, I want a seeded customer and the registered clients to exist after startup, so that I can log in without inserting rows by hand.

## Acceptance

- [ ] `customer` and `admin` exist with the fixed user ids and `customer_id` values in the design. `customer` has role `CUSTOMER`. `admin` has role `ADMIN`.
- [ ] `mobile-app`, `backoffice-web`, `postman`, and `payment-service` exist with the grants, scopes, and redirect URIs in the design. `postman` and `mobile-app` are public and require PKCE. `backoffice-web` and `payment-service` are confidential.
- [ ] `password_hash` and each confidential `client_secret` start with `{bcrypt}` and are not the plaintext. The encoder is `PasswordEncoderFactories.createDelegatingPasswordEncoder()`.
- [ ] The plaintext password, the client secrets, and the signing key are read from the environment. Startup fails when one is missing. The repository, including tests, has no password literal.
- [ ] `.gitignore` ignores `infra/identity/`.
