# US-4.1 Start the local stack

- Feature: [F4 Local infrastructure](README.md)
- Design: [Compose](../design.md#7-compose)

As a developer, I want `docker compose up` to start PostgreSQL, Kafka in KRaft mode, Redis, RabbitMQ, and Mailpit until they are healthy, so that later services have a local stack with no discovery server and no config server.

## Acceptance

- [ ] `infra/docker-compose.yml` defines `postgres`, `kafka`, `redis`, `rabbitmq`, and `mailpit`. The project `name` is `payment-flow`. There is no application container, no `restart` key, and no Eureka, Consul, Spring Cloud Config, or ZooKeeper.
- [ ] From `infra/`, `docker compose up -d` then `docker compose ps` shows all five healthy.
- [ ] Kafka is `apache/kafka:4.4.0`, `hostname` `kafka`, combined broker and controller. The laptop uses `HOST://localhost:9094`. A later container uses `PLAINTEXT://kafka:9092`. The controller listener is `1@kafka:9093` and is not published. `KAFKA_LOG_DIRS` is `/var/lib/kafka/data` on the named volume. Replication factor and min-ISR are 1 for the offsets topic, the transaction-state log, and the share-coordinator state topic. `CLUSTER_ID` is `5L6g3nShT-eMCtK--X86sw`.
- [ ] PostgreSQL 18 mounts its volume at `/var/lib/postgresql`, not `/var/lib/postgresql/data`. It creates database `payment_flow` for user `payment_flow`.
- [ ] `POSTGRES_PASSWORD` is `${POSTGRES_PASSWORD:-postgres}`. `infra/.env` is gitignored. Redis has no password. RabbitMQ stays `guest`/`guest`, and `loopback_users` is cleared so the published ports accept `guest`.
- [ ] Mailpit is `axllent/mailpit:v1.34.0` on ports 1025 and 8025, with no volume.
- [ ] Healthchecks are exec-form: `pg_isready -U payment_flow -d payment_flow`, `kafka-broker-api-versions.sh --bootstrap-server localhost:9092`, `redis-cli ping`, `rabbitmq-diagnostics -q ping`, and `/mailpit readyz`.
