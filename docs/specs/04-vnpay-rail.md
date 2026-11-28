# SPEC-04 VNPay rail

- Status: draft
- Depends on: SPEC-03
- Decisions: [0002](../adr/0002-identity-service.md)
- Context: [integration-service, VNPay row](../architecture/overview.md)

## Intent

Replace the always-approve stub with `integration-service` and one rail. The VNPay simulator speaks signed JSON over HTTPS, which is the smallest real integration: Camel, a signature, a callback, and a service-to-service call.

## Out of scope

- ISO 8583 and ISO 20022. SPEC-06 and SPEC-07.
- Decline, timeout, and unknown handling beyond what this rail needs to complete the happy path. The failure matrix is SPEC-05. This spec does include a callback that arrives once, with a valid signature.
- Rail selection by amount. Until more than one rail exists, outbound transfers in this spec go to VNPay-sim.

## Behavior

### Scenario: submit and callback

On `SubmitTransfer`, Camel maps the canonical payment to the VNPay JSON, signs it with HMAC-SHA512, and posts it. The simulator answers that the request was received. Later it calls the callback URL with the result and a valid signature. `integration-service` checks the signature, maps the result to `TransferAccepted`, and replies to the saga. The saga captures the hold as in SPEC-03.

### Scenario: a bad signature is ignored

A callback whose signature does not match is rejected and does not change the payment. The attempt is in `switch_message_log` with the account number masked.

### Scenario: name inquiry

`GET /api/v1/beneficiaries/lookup` on `payment-service` calls `integration-service` with a service token that has `integration:inquiry`. The integration service calls the simulator and returns the account holder name. A second lookup within a few minutes is served from Redis. A user token cannot call the integration endpoint directly.

### Scenario: the message log

Every outbound request and inbound callback is stored. The log row includes the correlation id and the payment id. Account numbers are masked.

## Acceptance

### Required

- [ ] An end-to-end transfer completes through the simulator's callback, and the ledger matches SPEC-03.
- [ ] A tampered callback leaves the payment where it was.
- [ ] The inquiry endpoint returns the name, the second call hits Redis, and a user token gets 403 on the integration port.
- [ ] Camel route tests cover the mapping and the signature with Testcontainers where a broker or database is involved.
- [ ] `payment-service` no longer depends on the SPEC-03 stub.

### Deferred

- [ ] The simulator admin API for delay, drop, and duplicate replies. SPEC-05, which needs those knobs.
- [ ] Routing under 500 million VND to Napas and the rest to Citad. That rule starts once those rails exist.

## Touch

- `services/integration-service`
- `simulators/switch-simulator` (VNPay endpoints only)
- `services/payment-service` (inquiry, and the stub removed)
