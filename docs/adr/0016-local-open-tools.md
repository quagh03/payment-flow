# ADR 0016 — Run locally, without a paid license

- Status: accepted
- Date: 2026-11-28

## Decision

Every component runs on a laptop via Docker Compose. Commercial products named in the job description are replaced by a local stand-in.

| Job description | This project |
|-----------------|--------------|
| IBM MQ | RabbitMQ |
| Oracle | PostgreSQL |
| AWS SQS / SNS | Kafka and RabbitMQ |
| Confluent Platform | Apache Kafka in KRaft mode |
| Flyway Teams | Flyway Community |
| T24, SmartVista, Napas, Citad, VNPay | Simulators in this repository |

Redis runs from the official image in Compose. It is used as a cache and a rate limiter, not as the ledger.

## Why

The project is personal. Nothing in the runtime should need a license key or a cloud account.

## Consequences

IBM MQ, Oracle, the Confluent Platform, T24, and SmartVista are not practised as products. The skills listed against them in the architecture are practised on the stand-ins.
