# ADR 0015 — No discovery and no config server

- Status: accepted
- Date: 2026-11-28

## Decision

Services find each other through Docker Compose DNS. Configuration comes from environment variables. There is no Eureka, Consul, or Spring Cloud Config.

## Why

Those servers earn their place when many instances register and deregister. This project runs one of each service on a laptop.

## Consequences

Adding Kubernetes later would replace both, and no application code depends on them now.
