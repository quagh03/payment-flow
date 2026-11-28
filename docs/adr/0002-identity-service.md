# ADR 0002 — Own identity service

- Status: accepted
- Date: 2026-11-28

## Decision

`identity-service` authenticates users, clients, and services. It is built on the OAuth2 authorization server in Spring Security (`spring-boot-starter-security-oauth2-authorization-server`). The framework owns the protocol endpoints. The user store, client store, roles, token claims, and key handling are written in this project.

Users log in with authorization code and PKCE. Services use client credentials.

## Why

The project needs authentication for three kinds of caller, and writing it is part of the learning. A custom `/login` that returns a JWT is the password grant OAuth 2.1 removed, and it leaves service-to-service calls unsolved. Running Keycloak would skip that learning.

## Consequences

Protocol endpoints keep the standard OAuth2 error format. Management endpoints use the common API envelope. `identity-service` stores users, not bank accounts. The `customer_id` claim is the only link to `account-service`. Kafka is not authenticated in the local setup.
