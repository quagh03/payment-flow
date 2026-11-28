# F4. Local infrastructure

A developer can start PostgreSQL, Kafka, Redis, RabbitMQ, and Mailpit. The Compose project name is `payment-flow`. DNS names are the service names. No application container is in the file.

- Depends on: nothing. Can be built beside [F2](../f2-envelope/README.md).
- Spec scenario: infrastructure comes up
- Design: [Compose](../design.md#7-compose)

## Stories

- [US-4.1 Start the local stack](us-4.1-start-the-local-stack.md)
