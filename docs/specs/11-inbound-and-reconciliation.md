# SPEC-11 Inbound transfer and reconciliation

- Status: idea
- Depends on: SPEC-06 or SPEC-07, and SPEC-02
- Decisions: [0007](../adr/0007-account-and-ledger-together.md)
- Context: [stretch goals](../architecture/overview.md)

A placeholder for the two stretch goals. Do not build from this file until it has been rewritten as a `draft` with real scenarios.

## Intent

Accept money that a switch sends to one of our accounts, and compare a day's posted payments with a settlement file from the simulator.

## Out of scope

- Whatever is not described when this spec is promoted. In particular it does not change the outbound unknown-outcome rules.

## Behavior

To be written before this leaves `idea`. The inbound flow credits the customer and debits the clearing account. Reconciliation reads a file, matches payment ids and amounts, and reports breaks. It does not silently post a correction.

## Acceptance

### Required

- [ ] Not yet. Add checks when the scenarios are written.

### Deferred

- [ ] Nothing yet.

## Touch

- To be named when the spec is drafted.
