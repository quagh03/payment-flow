# SPEC-10 Identity hardening

- Status: idea
- Depends on: SPEC-01
- Decisions: [0002](../adr/0002-identity-service.md)
- Context: [tokens and keys, and the management APIs](../architecture/overview.md)

This spec is a placeholder until SPEC-01 is done. Accept it by rewriting the scenarios in more detail and setting the status to `draft`, then `ready`.

## Intent

Close the gaps left on purpose in SPEC-01: repeated login failures lock the account, signing keys can rotate without rejecting live tokens, and an administrator can manage users, roles, and clients.

## Out of scope

- Replacing the authorization server with hand-written protocol endpoints.
- Authenticating Kafka.

## Behavior

### Scenario: lockout

A configurable number of failed passwords locks the account. Further attempts fail with `IDENTITY_ACCOUNT_LOCKED` until an administrator unlocks it. Every attempt, success or failure, is a row in `login_audit`.

### Scenario: key rotation

A new signing key is published in the key set before any token is signed with it. Tokens signed with the previous key still validate until they expire. The private key comes from the environment.

### Scenario: admin APIs

An `ADMIN` can create a user, assign a role, and register a client. A `CUSTOMER` receives 403. Responses use the common envelope.

### Scenario: logout

Logout revokes the refresh token. Access tokens expire on their own. A Redis denylist of token ids checked at the gateway is optional and, if built, is described here before the code.

## Acceptance

### Required

- [ ] Lockout, audit, rotation, and the admin APIs each have a test that matches the scenario.
- [ ] A token signed with the retired key validates until its `exp`, and not after.

### Deferred

- [ ] The Redis access-token denylist.

## Touch

- `services/identity-service`
- `services/api-gateway` only if the denylist is taken on
