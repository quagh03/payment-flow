# F4. Gateway

`api-gateway` is the only edge. It rejects a call with no token, rejects a call with the wrong scope, limits the login and token routes more tightly than the others, and forwards a correlation id. Protocol errors from identity pass through unchanged.

- Depends on: [F2](../f2-tokens/README.md) and [F3](../f3-resource-server/README.md)
- Spec scenario: the gateway enforces the edge
- Design: [gateway](../design.md#8-gateway)

## Stories

- [US-4.1 Reject a call without a token](us-4.1-reject-a-call-without-a-token.md)
- [US-4.2 Reject the wrong scope](us-4.2-reject-the-wrong-scope.md)
- [US-4.3 Limit the token endpoint](us-4.3-limit-the-token-endpoint.md)
- [US-4.4 Carry a correlation id](us-4.4-carry-a-correlation-id.md)
