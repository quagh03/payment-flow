# SPEC-02 Accounts and internal transfer

- Status: draft
- Depends on: SPEC-01
- Decisions: [0007](../adr/0007-account-and-ledger-together.md), [0010](../adr/0010-limits-in-postgres.md), [0014](../adr/0014-flyway-community.md)
- Context: [account-service](../architecture/overview.md)

## Intent

`account-service` holds accounts, balances, and a double-entry ledger, and it can move money between two accounts in the same bank inside one database transaction. This is the warm-up before the saga: no Kafka yet.

## Out of scope

- Holds, limits, and the outbound saga. The tables may be created if that makes the later migration smaller, but no API uses them until SPEC-03.
- Calls to `identity-service` beyond validating the token that `common-security` already validates.

## Behavior

### Scenario: open an account

An operator call creates a customer account in VND. The ledger balance and the available balance start at zero. An internal clearing account can be created the same way and is marked internal.

### Scenario: internal transfer

A transfer of a positive amount from account A to account B posts one journal entry: a debit line on A and a credit line on B for the same amount. Both balances move. The two balance rows are locked with `SELECT … FOR UPDATE` in ascending account id order.

### Scenario: not enough money

A transfer larger than the available balance is rejected. No journal entry is written. Balances are unchanged.

### Scenario: statement

The account owner can read the balance and the journal lines for their account. Another customer receives 404 or 403, not the data. The check uses `customer_id` from the token.

### Scenario: money type

Amounts round-trip as `NUMERIC(19,2)`. No `double` appears in the money path.

## Acceptance

### Required

- [ ] Flyway Community migrations create the account, balance, journal, and journal-line tables.
- [ ] An internal transfer test asserts debits equal credits, and both balances.
- [ ] An overdraft attempt leaves the database unchanged.
- [ ] Two concurrent transfers on the same account cannot drive the balance negative.
- [ ] A customer cannot read another customer's account.
- [ ] The service follows the hexagonal layout, and an ArchUnit test keeps the domain free of Spring and JPA.
- [ ] Hibernate updates go through a managed entity. A detached instance is not saved by accident.

### Deferred

- [ ] Daily and per-transaction limits. SPEC-03, in the same transaction as the hold.

## Touch

- `services/account-service`
- Gateway route `/api/v1/accounts/**`
