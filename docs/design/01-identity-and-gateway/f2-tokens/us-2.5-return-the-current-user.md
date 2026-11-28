# US-2.5 Return the current user

- Feature: [F2 Tokens](README.md)
- Design: [authorization server](../design.md#62-authorization-server)

As a signed-in customer, I want `GET /api/v1/users/me` in the common envelope, so that I can read my id without parsing an OAuth2 body.

## Acceptance

- [ ] With the customer access token, the call is 200 and `application/json`. `code` is `SUCCESS`. `data.userId` and `data.customerId` are the seeded values. `data.roles` contains `CUSTOMER`.
- [ ] The controller reads the caller through `CurrentUser` and returns `ApiResponse.ok`.
- [ ] The `payment-service` token receives 403. `code` is `USER_TOKEN_REQUIRED`. `message` is `A user token is required`. `errors` is an empty array.
- [ ] The three filter chains are the authorization-server chain, the `/api/**` resource-server chain, and the form-login chain, in that order.
