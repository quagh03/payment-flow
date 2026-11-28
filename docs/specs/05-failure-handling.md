# SPEC-05 Failure handling

- Status: draft
- Depends on: SPEC-04
- Decisions: [0008](../adr/0008-orchestrated-saga.md), [0009](../adr/0009-outbox-and-idempotency.md)
- Context: [saga states and the unknown outcome](../architecture/overview.md)

## Intent

The payment behaves correctly when the rail says no, when the rail says nothing, and when the same answer arrives twice. This is the spec that teaches compensation.

## Out of scope

- Napas reversal messages and Citad status requests. Those rails do not exist yet. The unknown path in this spec uses the VNPay query API.
- Manual repair tools beyond recording `MANUAL_REVIEW`.

## Behavior

### Scenario: the rail declines

The simulator is set to decline. The saga receives `TransferRejected`, sends `ReleaseHold`, and ends in `FAILED`. The hold is gone. The ledger is unchanged. A `PaymentFailed` event is published.

### Scenario: the rail does not answer

The simulator is set to drop the response. The payment moves to `UNKNOWN`. The hold stays. `integration-service` calls the VNPay query API. A confirmed success moves the saga to `CAPTURING`. A confirmed failure moves it to `RELEASING`.

### Scenario: the outcome stays unknown

After the retry budget, the payment is `MANUAL_REVIEW` and the hold is still open. No journal entry exists.

### Scenario: a late answer

A callback for a payment already in `COMPLETED`, `FAILED`, or `MANUAL_REVIEW` does not move it again.

### Scenario: a duplicate answer

Two callbacks with the same provider reference produce one capture.

### Scenario: the sweeper

A payment left in `SUBMITTING` or `UNKNOWN` past its deadline is picked up by a scheduled job and sent through the inquiry path. The job can run on more than one instance without double-resolving, using a row lock.

### Scenario: poison messages

A handler that throws on a given message is retried on the retry topics with backoff, then lands on the dead letter topic. The payment is not left without a recorded failure of that message.

## Acceptance

### Required

- [ ] Decline, drop, late callback, and duplicate callback are each demonstrated through the simulator admin API.
- [ ] `UNKNOWN` never captures and never releases on the timeout alone.
- [ ] `MANUAL_REVIEW` still has its hold, and a later callback does not post the ledger.
- [ ] The sweeper moves a stuck payment, and two overlapping runs do not post twice.
- [ ] A dead-lettered message is visible on the dead letter topic and does not block the partition for other payments.

### Deferred

- [ ] Rail-specific inquiry: ISO 8583 reversal in SPEC-06, `pacs.028` in SPEC-07. The resolution interface should already allow a second strategy without rewriting the saga.

## Touch

- `services/payment-service` (states, sweeper)
- `services/integration-service` (query, dedupe)
- `services/account-service` (`ReleaseHold` already sketched in SPEC-03; it must be real here)
- `simulators/switch-simulator` admin API
