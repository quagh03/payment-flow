# F5. Pipeline

A change to the libraries is built and tested without a local Maven install. The job caches `.m2/repository` under the project directory and points Maven at that same path.

- Depends on: [F1](../f1-reactor/README.md) and [F3](../f3-http-rendering/README.md), so `verify` already runs the envelope tests.
- Spec scenario: CI runs the build, and `common/` selects it
- Design: [CI](../design.md#8-ci)

## Stories

- [US-5.1 Run verify in CI](us-5.1-run-verify-in-ci.md)
