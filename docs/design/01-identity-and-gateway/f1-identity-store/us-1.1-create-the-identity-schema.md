# US-1.1 Create the identity schema

- Feature: [F1 Identity store](README.md)
- Design: [database](../design.md#4-database), [CI](../design.md#10-ci)

As a developer, I want `identity-service` to own a PostgreSQL database with the authorization-server tables and the user tables, so that tokens and users survive a restart.

## Acceptance

- [ ] The root reactor includes `services`. `services/pom.xml` aggregates `identity-service` and `api-gateway`. `identity-service` binds `spring-boot-maven-plugin`.
- [ ] Compose mounts `infra/postgres/init/10-identity-database.sql`, which creates database `identity` owned by `payment_flow`. No new Compose service is added.
- [ ] Flyway runs `V1__authorization_server.sql`, `V2__users.sql`, and `V3__roles.sql`. `blob` columns are `text`. Hibernate `ddl-auto` is `none`.
- [ ] `V3` inserts `CUSTOMER`, `OPERATOR`, and `ADMIN`, and the five user permissions. It does not insert a password, a user, or a client secret.
- [ ] The verify workflow runs on the GitHub-hosted runner with Temurin 25, adds `services/**` to its path lists, and still runs `./mvnw -B verify`. Testcontainers can see Docker.
