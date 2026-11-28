# SPEC-09 Observability and load

- Status: draft
- Depends on: SPEC-05
- Decisions: [0001](../adr/0001-java-25-spring-boot-4.md), [0004](../adr/0004-correlation-scoped-value.md)
- Context: [observability and performance](../architecture/overview.md)

## Intent

One payment is one trace, the dashboards show where time is spent, and a load run on the laptop meets the targets below or the gap is written down.

## Out of scope

- Multi-region, Kubernetes, and a service mesh.
- Changing the saga to hit a number. If a target is missed, record the bottleneck in this spec under a "Result" heading. Do not weaken the money rules to pass the test.

## Behavior

### Scenario: one trace

A completed transfer produces a trace that includes the gateway, `payment-service`, `account-service`, and `integration-service`. The correlation id in the logs equals the one in the HTTP response.

### Scenario: dashboards

Grafana shows payments per second, latency per saga step, outcome by rail and response code, outbox lag, and consumer lag.

### Scenario: load

Against a rail delay of 100 ms, `POST /payments/transfers` holds p99 under 200 ms at 300 requests per second, and end-to-end completion holds p95 under 2 seconds. A run that also injects declines and drops leaves the ledger invariants intact.

## Acceptance

### Required

- [ ] Compose can start Prometheus, Grafana, and Tempo, and a completed payment is one trace.
- [ ] Logs are JSON and carry `correlationId` and `paymentId`.
- [ ] The k6 script in `load-tests/` runs the scenario above.
- [ ] The result, met or missed, is written at the bottom of this file with the date and the one bottleneck that dominated.

### Deferred

- [ ] Tuning experiments: virtual threads, compact object headers, pool sizes, Kafka batching. Notes go in this file when tried. They are not required for `done`.

## Touch

- `infra/observability`
- Each service's telemetry configuration
- `load-tests/`

## Result

Not run yet.
