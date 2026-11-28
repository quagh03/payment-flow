# SPEC-00 features

- Spec: [SPEC-00 Platform skeleton](../../specs/00-platform-skeleton.md)
- Design: [detailed design](design.md)

A story is done when its own acceptance boxes are ticked. Ticking a story does not tick the spec.

Build order: F1, then F2 and F4 in either order, then F3, then F5. F3 needs F2. F5 needs a green `./mvnw verify`, so it lands last.

| Feature | Depends on | Stories | Spec scenario |
|---------|------------|---------|---------------|
| [F1 Reactor](f1-reactor/README.md) | nothing | [US-1.1](f1-reactor/us-1.1-verify-the-reactor.md) | The reactor builds |
| [F2 Envelope](f2-envelope/README.md) | F1 | [US-2.1](f2-envelope/us-2.1-build-a-success-value.md), [US-2.2](f2-envelope/us-2.2-build-a-failure-value.md), [US-2.3](f2-envelope/us-2.3-throw-a-business-failure.md) | Success and error shapes, without HTTP |
| [F3 HTTP rendering](f3-http-rendering/README.md) | F2 | [US-3.1](f3-http-rendering/us-3.1-return-the-success-envelope.md) to [US-3.5](f3-http-rendering/us-3.5-carry-a-correlation-id.md) | Success envelope, error envelope, correlation id |
| [F4 Local infrastructure](f4-local-infrastructure/README.md) | nothing | [US-4.1](f4-local-infrastructure/us-4.1-start-the-local-stack.md) | Infrastructure comes up |
| [F5 Pipeline](f5-pipeline/README.md) | F1 and F3 | [US-5.1](f5-pipeline/us-5.1-run-verify-in-ci.md) | CI runs the build, and `common/` selects it |

Out of these stories: identity, accounts, payments, the other `common-*` modules, OpenAPI, paging, the observability stack, virtual threads, and per-service CI path filters.
