# US-1.1 Verify the reactor

- Feature: [F1 Reactor](README.md)
- Design: [repository](../design.md#2-repository), [parent POM](../design.md#3-parent-pom)

As a developer, I want `./mvnw verify` at the root to compile every module that exists, so that Java 25 and the dependency versions are fixed in one place.

## Acceptance

- [ ] The root POM extends `spring-boot-starter-parent` 4.2.0 and sets `java.version` to 25.
- [ ] `common/pom.xml` aggregates `common-core` and `common-web`. No `services/` directory.
- [ ] Child modules omit versions for anything the Boot BOM manages.
- [ ] The Maven wrapper is committed. `./mvnw verify` from the root exits 0.
- [ ] `.gitignore` ignores `target/`, `.idea/`, `*.iml`, `.DS_Store`, and `infra/.env`.
