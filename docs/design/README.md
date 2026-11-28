# Design

One folder per spec that has a design. The spec in [specs/](../specs/README.md) stays the contract. This tree is how that spec is built. A design can exist while the spec is still `draft`. Coding waits until the spec is `ready`.

```
00-platform-skeleton/
├── design.md
├── f1-reactor/
├── f2-envelope/
├── f3-http-rendering/
├── f4-local-infrastructure/
└── f5-pipeline/
01-identity-and-gateway/
├── design.md
├── f1-identity-store/
├── f2-tokens/
├── f3-resource-server/
└── f4-gateway/
```

A feature folder has a `README.md` and one file per user story. Tick a story in its own file. The spec checklist is still what makes the spec `done`.
