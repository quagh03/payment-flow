# F2. Tokens

`identity-service` issues access tokens and publishes the public key. The framework owns the protocol endpoints. This feature owns the claims, the scope intersection, the refresh-token settings, and `GET /api/v1/users/me`.

- Depends on: [F1](../f1-identity-store/README.md) and [F3](../f3-resource-server/README.md)
- Spec scenario: a user logs in, a service authenticates, keys are published
- Design: [identity-service](../design.md#6-identity-service)

## Stories

- [US-2.1 Log in with authorization code](us-2.1-log-in-with-authorization-code.md)
- [US-2.2 Issue a service token](us-2.2-issue-a-service-token.md)
- [US-2.3 Publish the signing key](us-2.3-publish-the-signing-key.md)
- [US-2.4 Rotate the refresh token](us-2.4-rotate-the-refresh-token.md)
- [US-2.5 Return the current user](us-2.5-return-the-current-user.md)
