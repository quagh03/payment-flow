# ADR 0001 — Java 25 and Spring Boot 4

- Status: accepted
- Date: 2026-11-28

## Decision

The project builds on Java 25 or newer and Spring Boot 4.x. That brings Spring Framework 7, Jakarta EE 11, Tomcat 11, Jackson 3, Hibernate ORM 7, and JUnit 6.

Apache Camel is 4.22 or newer, the first line that supports both Spring Boot 4 and Java 25. The gateway uses the Spring Cloud release train that matches the chosen Boot line (Gateway 5).

## Why

The job description names Java 17/21 and Spring Boot 3. A new codebase should start on the current long-term Java release and the Boot generation that supports it. The skills transfer.

## Consequences

Patch versions live in the parent POM. Undertow is not an option. Hibernate ORM 7 does not reattach a detached entity, so updates go through a managed entity or an explicit merge. Tests use JUnit 6.
