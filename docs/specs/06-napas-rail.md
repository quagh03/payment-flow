# SPEC-06 Napas rail

- Status: draft
- Depends on: SPEC-05
- Decisions: [0012](../adr/0012-jpos.md)
- Context: [Napas row of the rail table](../architecture/overview.md)

## Intent

Transfers selected for the Napas rail are sent as ISO 8583 over a persistent TCP connection, and a lost response is repaired with a reversal.

## Out of scope

- The Citad rail.
- A production Napas specification. Fields follow the public ISO 8583 layout used by the simulator, documented in this spec's mapping table once the route is written. Add that table here when the fields are chosen, and treat it as part of the spec.

## Behavior

### Scenario: approved financial transaction

For a transfer under 500 million VND, Camel builds an `0200`, sends it on the length-prefixed TCP connection, and reads the `0210`. An approval code maps to `TransferAccepted`. STAN and RRN are stored with the payment so a later reversal can quote them.

### Scenario: declined

A `0210` with a decline code maps to `TransferRejected`. The saga releases the hold as in SPEC-05.

### Scenario: no response

The connection gets no `0210` within the timeout. The payment is `UNKNOWN` and the hold stays. `integration-service` sends `0420` using the original STAN and RRN, and repeats until a `0430` arrives, then reports the transfer failed.

### Scenario: sign-on

The route sends `0800` when the connection comes up and answers an echo. A transfer is not sent before sign-on has succeeded.

## Acceptance

### Required

- [ ] An under-limit transfer completes over TCP and posts the ledger.
- [ ] A decline releases the hold and does not post.
- [ ] Dropping the `0210` produces a `0420`, and the hold is released only after `0430`.
- [ ] A second `0210` after the payment is terminal does not post again.
- [ ] jPOS is used for the bitmap and the field packing. A unit test covers the field mapping without the network.
- [ ] The rail selection rule sends amounts under 500 million VND here and leaves larger amounts for Citad once SPEC-07 exists. Until then, larger amounts stay on VNPay and the test records that.

### Deferred

- [ ] Nothing under this spec.

## Touch

- `services/integration-service`
- `simulators/switch-simulator` (TCP listener)
