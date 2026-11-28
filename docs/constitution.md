# Constitution

Rules that hold for every spec. A spec may add detail. It does not override these.

1. **Spec before code.** Behavior is described in an accepted spec before it is implemented. A `draft` or an `idea` is not a license to code.
2. **You code by default.** An AI session implements one `ready` spec when you ask it to, then stops. It does not mark the spec `done` and it does not open the next one.
3. **Money is exact.** Amounts are `BigDecimal` in Java and `NUMERIC(19,2)` plus a currency code in PostgreSQL. A journal entry balances. Available balance is ledger balance minus holds, and it does not go below zero. A payment has at most one hold and at most one posting.
4. **An unknown switch outcome is not a guess.** If the switch does not answer, the hold stays. The payment waits for an inquiry or a reversal. It is not captured and it is not released on a timeout.
5. **Each service owns its data.** One database per service. No cross-database queries and no shared tables.
6. **Money writes are asynchronous.** A service that changes money does not call another service's write API over HTTP. Commands and events go through Kafka. A read-only lookup over HTTP is allowed, and the caller uses its own service token.
7. **Only the integration service speaks external formats.** Other services use the canonical payment model. They never see an ISO 8583 message, an ISO 20022 document, or a partner JSON body.
8. **Delivery is at least once, so handling is idempotent.** State and the outgoing message commit in one database transaction, then a relay publishes. Consumers record the message id in the same transaction as their work.
9. **Shared modules are plumbing.** `common-*` holds contracts and technical support. Domain rules stay inside the service that owns them. A second service needing a class is the moment it moves into `common`.
10. **The stack is the one in the architecture baseline.** Java 25 or newer, Spring Boot 4, and the libraries pinned with it. Everything runs locally in Docker, with no paid license. Redis runs in Docker. Flyway stays on the community edition.
11. **Secrets stay out of the repository.** Keys, passwords, and client secrets come from the environment.
