# US-4.1 Start the local stack

- Feature: [F4 Local infrastructure](README.md)
- Design: [Compose](../design.md#7-compose)

As a developer, I want `docker compose up` to start PostgreSQL, Kafka in KRaft mode, Redis, RabbitMQ, and Mailpit until they are healthy, so that later services have a local stack with no discovery server and no config server.

## Acceptance

- [ ] `infra/docker-compose.yml` defines those five services and no application container.
- [ ] `docker compose ps` shows all five healthy.
- [ ] Kafka is `apache/kafka:4.4.0`, combined broker and controller. Host tools use `localhost:9094`. A later container uses `kafka:9092`.
- [ ] PostgreSQL 18 mounts its volume at `/var/lib/postgresql` and creates the database `payment_flow`.
- [ ] `POSTGRES_PASSWORD` comes from the environment and defaults to `postgres` for local use. `infra/.env` is gitignored.
- [ ] The file contains no Eureka, Consul, Spring Cloud Config, or ZooKeeper.
