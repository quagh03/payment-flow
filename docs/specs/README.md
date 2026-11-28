# Specs

A spec is the contract for one slice of the system. It says what must be true when the slice is done. The architecture says how the system is shaped. The constitution says the rules that apply to every slice.

## Lifecycle

`idea` → `draft` → `ready` → `building` → `done`

You change the status, in the spec and on the [status board](../README.md). `ready` means you have read it and accepted it. Coding starts at `ready`.

## What a spec contains

| Section | Purpose |
|---------|---------|
| Header | Status, what it depends on, which decisions apply |
| Intent | The outcome, in a few sentences |
| Out of scope | What this slice must not grow to include |
| Behavior | Scenarios. Each one is something a test or a manual call can show |
| Acceptance | Checkboxes. Required ones gate `done`. Deferred ones are named so they are not forgotten, and they do not gate `done` |
| Touch | Modules this slice is allowed to create or change |

## While building

Fill in nothing ahead of time. When a scenario turns out to be wrong, edit the spec first, then the code. If the edit changes a decision, add or replace an ADR.

An AI session that is asked to implement a spec:

- reads the constitution, this spec, and the links in the header
- implements the required acceptance checks
- leaves deferred checks undone
- does not change the status

## Template

Copy this when a new slice appears. Give it the next number and add a row to the status board.

```markdown
# SPEC-NN Title

- Status: draft
- Depends on: SPEC-NN
- Decisions: ADR-NNNN

## Intent

## Out of scope

## Behavior

### Scenario:

## Acceptance

### Required

- [ ]

### Deferred

- [ ]

## Touch
```
