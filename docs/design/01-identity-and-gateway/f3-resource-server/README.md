# F3. Resource server

`common-security` is the servlet resource-server auto-configuration. A service depends on the jar and does not declare a `SecurityFilterChain`. Keys are fetched from `jwk-set-uri`. The issuer is checked separately and is not used to discover keys.

- Depends on: nothing in this spec. It can be built beside [F1](../f1-identity-store/README.md)
- Spec scenario: a resource server validates a token with the published key and does not call identity on each request
- Design: [common-security](../design.md#7-common-security)

## Stories

- [US-3.1 Accept the published key](us-3.1-accept-the-published-key.md)
- [US-3.2 Map scopes and read the user](us-3.2-map-scopes-and-read-the-user.md)
