# SPEC-01 features

- Spec: [SPEC-01 Identity and gateway](../../specs/01-identity-and-gateway.md)
- Design: [detailed design](design.md)

A story is done when its own acceptance boxes are ticked. Ticking a story does not tick the spec. The spec stays `draft` until it is accepted. This design is not a license to code.

Build order: F1 and F3 in either order, then F2, then F4. F2 needs the user store and `CurrentUser`. F4 needs the converter from F3 and the identity routes from F2.

| Feature | Depends on | Stories | Spec scenario |
|---------|------------|---------|---------------|
| [F1 Identity store](f1-identity-store/README.md) | SPEC-00 | [US-1.1](f1-identity-store/us-1.1-create-the-identity-schema.md), [US-1.2](f1-identity-store/us-1.2-seed-users-and-clients.md) | Passwords are stored hashed, and seed data exists |
| [F2 Tokens](f2-tokens/README.md) | F1 and F3 | [US-2.1](f2-tokens/us-2.1-log-in-with-authorization-code.md) to [US-2.5](f2-tokens/us-2.5-return-the-current-user.md) | A user logs in, a service authenticates, keys are published |
| [F3 Resource server](f3-resource-server/README.md) | nothing in this spec | [US-3.1](f3-resource-server/us-3.1-accept-the-published-key.md), [US-3.2](f3-resource-server/us-3.2-map-scopes-and-read-the-user.md) | A resource server validates a token without calling identity on each request |
| [F4 Gateway](f4-gateway/README.md) | F2 and F3 | [US-4.1](f4-gateway/us-4.1-reject-a-call-without-a-token.md) to [US-4.4](f4-gateway/us-4.4-carry-a-correlation-id.md) | The gateway enforces the edge |

Out of these stories: lockout, key rotation, admin APIs, logout, an access-token denylist, payment and account behavior, Kafka authentication, and a client-credentials caller interceptor.
