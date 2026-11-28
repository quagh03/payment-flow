# SPEC-08 Notifications

- Status: draft
- Depends on: SPEC-03
- Decisions: [0009](../adr/0009-outbox-and-idempotency.md)
- Context: [notification-service](../architecture/overview.md)

This can be built as soon as `PaymentCompleted` and `PaymentFailed` are published. It does not depend on the rails.

## Intent

The customer is told when a payment completes or fails. The service exists to practise a consumer that is idempotent and that survives a bad message.

## Out of scope

- A real SMS gateway or a real mailbox. Email goes to Mailpit. SMS is a log line.
- Choosing the channel from a preference screen. The seeded user has one email and one phone number.

## Behavior

### Scenario: completed

A `PaymentCompleted` event produces one email in Mailpit containing the payment id, the amount, and the status, and one SMS log line.

### Scenario: failed

A `PaymentFailed` event produces the same pair, with the failure, and without a claim that money moved.

### Scenario: duplicate event

The same message id delivers one email, not two.

### Scenario: a bad message

A payload that cannot be handled is retried and then dead-lettered. Later payments are still notified.

## Acceptance

### Required

- [ ] Mailpit shows one email per completed payment in an end-to-end run.
- [ ] Replaying the event does not send a second email.
- [ ] A poisoned message reaches the dead letter topic, and a following good message is still delivered.

### Deferred

- [ ] Nothing under this spec.

## Touch

- `services/notification-service`
