# Payment Flow

A learning project: a bank customer sends money to an account at another bank, through a simulated switch. The docs are the context for that project. Code follows an accepted spec.

## How the docs are split

| Document | What it answers | When it changes |
|----------|-----------------|-----------------|
| [context.md](context.md) | What the tree contains today | After a change that alters that picture |
| [constitution.md](constitution.md) | The rules that apply to every change | Rarely |
| [glossary.md](glossary.md) | What the words mean | When a new domain word appears |
| [architecture/overview.md](architecture/overview.md) | How the system is shaped | When the structure changes |
| [adr/](adr/README.md) | Why a choice was made | When a choice is made or reversed |
| [specs/](specs/README.md) | What to build next, and how to know it is done | As you work |
| [design/](design/README.md) | How an accepted spec is built, feature by feature | When that spec's design changes |

Read [context.md](context.md) and the constitution first, then this board. Open a spec when you are about to build it. Open the architecture when the spec points at a rule you do not remember. After a change that alters what is built, update `context.md`. Status on this board stays yours to change.

## Hybrid workflow

You write the code. An AI session writes code only when you hand it one spec.

1. Pick a spec whose status is `ready`, or accept a `draft` by changing it to `ready` yourself.
2. Build it. Default is you, in the editor. To use an AI, point it at that spec and tell it to follow [constitution.md](constitution.md). One spec per session.
3. Tick the acceptance checklist in the spec as items become true.
4. When every required box is ticked, set the status here and in the spec to `done`.

Status is yours to change. An AI does not move a spec to `done`, and it does not start the next spec on its own.

| Status | Meaning |
|--------|---------|
| `idea` | Named, not specified enough to build |
| `draft` | Specified. Read it, then accept it or edit it |
| `ready` | Accepted. This is the only status that may be coded |
| `building` | Work is underway. Put your name in the note |
| `done` | Required acceptance checks are ticked |

## Status board

Current focus: SPEC-00 platform skeleton.

| Spec | Status | Note |
|------|--------|------|
| [SPEC-00 Platform skeleton](specs/00-platform-skeleton.md) | ready | [Design](design/00-platform-skeleton/README.md) |
| [SPEC-01 Identity and gateway](specs/01-identity-and-gateway.md) | draft | Login, service tokens, gateway |
| [SPEC-02 Accounts and internal transfer](specs/02-accounts-and-internal-transfer.md) | draft | Ledger, holds, one local transaction |
| [SPEC-03 Outbound saga](specs/03-outbound-saga.md) | draft | Kafka saga, stub rail that always approves |
| [SPEC-04 VNPay rail](specs/04-vnpay-rail.md) | draft | First real rail: signed JSON |
| [SPEC-05 Failure handling](specs/05-failure-handling.md) | draft | Decline, timeout, unknown, duplicates |
| [SPEC-06 Napas rail](specs/06-napas-rail.md) | draft | ISO 8583 |
| [SPEC-07 Citad rail](specs/07-citad-rail.md) | draft | ISO 20022 over RabbitMQ |
| [SPEC-08 Notifications](specs/08-notifications.md) | draft | |
| [SPEC-09 Observability and load](specs/09-observability-and-load.md) | draft | |
| [SPEC-10 Identity hardening](specs/10-identity-hardening.md) | idea | Lockout, key rotation, admin APIs. Any time after SPEC-01 |
| [SPEC-11 Inbound and reconciliation](specs/11-inbound-and-reconciliation.md) | idea | Stretch |

SPEC-02, SPEC-03, and SPEC-05 are the core of the payment learning. One rail (SPEC-04) done properly is enough before SPEC-06 and SPEC-07.

## When an AI session codes

Give it this, and nothing wider:

- [context.md](context.md), so it sees what the tree already contains.
- This file, so it sees the status and the rule about one spec.
- [constitution.md](constitution.md).
- The single spec, plus the architecture sections and ADRs that spec links to.

It implements the required acceptance checks. It leaves deferred checks alone. It does not edit the status board. It updates `context.md` when the change alters what is built.
