# ADR 0013 — Maven multi-module

- Status: accepted
- Date: 2026-11-28

## Decision

The repository is a Maven multi-module build. The parent POM owns versions.

## Why

Maven is the common build tool in the banking codebases this project is practice for.

## Consequences

Each service is a module, builds its own image, and owns its Flyway migrations. A service does not depend on another service's module. Gradle would also satisfy the job description, and it is not the choice here.
