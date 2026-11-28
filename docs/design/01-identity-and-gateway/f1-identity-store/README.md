# F1. Identity store

`identity-service` gets its own database on the PostgreSQL instance already in Compose. Flyway creates the authorization-server tables and the user tables. The seed runner writes users and clients. Passwords and client secrets are hashed. The plaintext is not in the database and not in the repository.

- Depends on: SPEC-00, for the parent POM, Compose, and `common-web`
- Spec scenario: passwords are stored hashed, and the seed creates a user, a `customer_id`, and the three clients
- Design: [database](../design.md#4-database), [seed](../design.md#5-seed-passwords-and-clients)

## Stories

- [US-1.1 Create the identity schema](us-1.1-create-the-identity-schema.md)
- [US-1.2 Seed users and clients](us-1.2-seed-users-and-clients.md)
