# SPEC-07 Citad rail

- Status: draft
- Depends on: SPEC-05
- Decisions: [0011](../adr/0011-rabbitmq-for-citad.md)
- Context: [Citad row and the RabbitMQ paragraph](../architecture/overview.md)

SPEC-06 is not required first. Either rail can follow SPEC-05.

## Intent

Transfers of 500 million VND and above are sent as ISO 20022 XML over RabbitMQ, and an unknown outcome is resolved with a status request.

## Out of scope

- IBM MQ and the JMS API.
- A production Citad specification. The documents are `pacs.008`, `pacs.002`, and `pacs.028` built from the public schemas.

## Behavior

### Scenario: approved transfer

Camel builds a `pacs.008` and publishes it with a correlation id and a reply queue. The simulator replies with a `pacs.002` reporting acceptance. The saga captures the hold.

### Scenario: rejected transfer

A `pacs.002` reporting rejection maps to `TransferRejected`. The hold is released.

### Scenario: no reply

The reply does not arrive before the timeout. The payment is `UNKNOWN` and the hold stays. `integration-service` publishes a `pacs.028`. The returning `pacs.002` decides capture or release.

### Scenario: dead letters

A message the simulator cannot route, or one that expires, arrives on the dead-letter exchange and is visible there. It does not get acknowledged as success.

## Acceptance

### Required

- [ ] An over-limit transfer completes through RabbitMQ and posts the ledger to the Citad clearing account.
- [ ] A rejection releases the hold.
- [ ] A missing reply produces a `pacs.028`, and the hold does not move until the status report arrives.
- [ ] A duplicate `pacs.002` does not post twice.
- [ ] XSD-generated classes are what the route marshals. A test asserts the correlation id and the reply queue.
- [ ] Amounts under 500 million VND still go to Napas when SPEC-06 is done, and to VNPay until it is.

### Deferred

- [ ] Nothing under this spec.

## Touch

- `services/integration-service`
- `simulators/switch-simulator` (AMQP consumer)
- Compose already has RabbitMQ from SPEC-00.
