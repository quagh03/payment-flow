# US-4.3 Limit the token endpoint

- Feature: [F4 Gateway](README.md)
- Design: [gateway](../design.md#8-gateway)

As the gateway, I want the login and token routes to allow fewer calls than the other routes, so that a client cannot hammer the token endpoint at the normal API rate.

## Acceptance

- [ ] The auth route uses Redis `RequestRateLimiter` with replenish rate 5 and burst 10. The users route uses replenish rate 50 and burst 100. The key on the auth route is the client IP.
- [ ] With the test limit of replenish 1 and burst 1, the second immediate `POST /oauth2/token` is 429. The body is the envelope, `code` `RATE_LIMITED`. The upstream sees one request.
- [ ] `throwOnLimit` is true. The 429 body is written by the gateway error handler.
