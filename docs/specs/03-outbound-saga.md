# SPEC-03 Outbound saga

- Status: draft
- Depends on: SPEC-02
- Decisions: [0008](../adr/0008-orchestrated-saga.md), [0009](../adr/0009-outbox-and-idempotency.md), [0010](../adr/0010-limits-in-postgres.md)
- Context: [saga, topics, and reliable messaging](../architecture/overview.md)

## Intent

A customer can start an outbound transfer and receive a payment id immediately. `payment-service` drives the saga. `account-service` holds and then captures funds. A stub stands in for the switch and always approves. No ISO message yet.

## Out of scope

- Real rails, timeouts, declines, and the unknown state. SPEC-04 adds the first rail. SPEC-05 adds failure.
- Notifications. The `PaymentCompleted` event is published. Nothing sends an email until SPEC-08.
- Debezium. The relay polls.

## Behavior

### Scenario: the transfer is accepted for processing

`POST /api/v1/payments/transfers` with an `Idempotency-Key` validates the body, stores the payment in `HOLDING_FUNDS`, writes the outbox row in that same transaction, and returns HTTP 202 with the payment id. The body includes the source account, the beneficiary account and bank, the amount, and the currency.

### Scenario: a retry does not create a second payment

The same customer and the same idempotency key return the original payment id. The guarantee is a unique constraint. Redis may short-circuit the lookup.

### Scenario: happy path

The saga sends `HoldFunds`. `account-service` checks the per-transaction and daily limits, locks the balance, creates one hold, and replies `FundsHeld`. The available balance drops by the amount. The ledger balance does not.

The saga sends `SubmitTransfer`. The stub replies `TransferAccepted`.

The saga sends `CaptureHold`. `account-service` posts one journal entry, debiting the customer and crediting the clearing account, closes the hold, and replies `HoldCaptured`. The payment becomes `COMPLETED` and a `PaymentCompleted` event is written to the outbox.

### Scenario: a duplicate message does nothing

Delivering `HoldFunds` twice creates one hold. Delivering `CaptureHold` twice creates one journal entry. The consumer records the message id in the same transaction as the work.

### Scenario: the owner can read the payment

`GET /api/v1/payments/{id}` returns the status for the customer who created it. Another customer does not see it.

### Scenario: limits reject the hold

A transfer over the per-transaction limit or the remaining daily limit replies `FundsHoldRejected`. The payment becomes `FAILED`. No hold is left open.

## Acceptance

### Required

- [ ] The 202 response returns before the saga finishes. A following GET shows the payment moving and then `COMPLETED`.
- [ ] Repeating the POST with the same idempotency key does not create a second row.
- [ ] After completion, the customer ledger is down by the amount, the clearing account is up by the amount, and the hold is closed.
- [ ] Available balance during `SUBMITTING` equals the ledger balance minus the hold.
- [ ] A replayed command does not double-hold or double-post. Unique constraints on `hold.payment_id` and `journal_entry.payment_id` exist.
- [ ] Messages use the common envelope and the topics listed in the architecture. Records sit under a sealed interface in `common-contracts`.
- [ ] The outbox relay uses `FOR UPDATE SKIP LOCKED`. Stopping Kafka and restarting it does not lose a committed message.
- [ ] `common-messaging` is what the services use for the outbox, the consumer deduplication, and the Kafka defaults.

### Deferred

- [ ] Stuck-payment sweeper. SPEC-05.
- [ ] Name inquiry. SPEC-04, because it needs a real integration service.

## Touch

- `services/payment-service`
- `services/account-service` (holds, limits, capture, release command handlers)
- `common/common-messaging`, `common/common-contracts`
- A stub participant that consumes `SubmitTransfer` and replies `TransferAccepted`. It is replaced by `integration-service` in SPEC-04.
