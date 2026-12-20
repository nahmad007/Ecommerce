# 05 · Reliability and observability

[Portfolio index](../README.md) · Proposed reference design

## Objective

Identify what failed, assess customer impact, recover safely and prevent recurrence across an asynchronous commerce workflow. Observability is useful only when telemetry and operating procedures connect to business invariants.

```mermaid
flowchart LR
    A["Checkout API"] --> B["Order intake"]
    B --> K["Event broker"]
    K --> W["Workflow workers"]
    W --> F["Fulfillment / payment"]
    A -. telemetry .-> T["Logs, metrics & traces"]
    B -. telemetry .-> T
    W -. telemetry .-> T
    F -. telemetry .-> T
    K -. backlog metrics .-> T
    T --> D["Dashboards & alerts"]
    D --> O["Operations triage"]
    O --> R["Controlled replay / reconciliation"]
    R --> W
```

## Signals and dimensions

| Signal | Why it matters |
| --- | --- |
| Checkout success and latency p50/p95/p99 | User-facing availability and tail latency |
| Accepted-to-processed duration | Detect downstream processing delays |
| Oldest pending outbox/event age | Backlogs that volume counts alone may hide |
| Reservation conflicts and expiry count | Stock contention and abandoned holds |
| Payment unknown-outcome count | Unresolved financial risk |
| Retry/quarantine growth | Dependency failures and poison messages |

Use stable order and correlation IDs in searchable, sanitized logs. Trace propagation across queues may require explicit context handling. Avoid customer identifiers as metric labels; high-cardinality labels raise storage and query cost.

## Triage runbook: accepted orders not progressing

1. Establish the affected period, channel and customer-facing symptom; distinguish acceptance failure from processing delay.
2. Check intake latency and error rate, durable acceptance counts, outbox age, broker lag and worker throughput.
3. Trace representative affected order references across the intake, message and workflow.
4. Identify transient dependency failures, schema incompatibility, hot partitions or a deployment regression.
5. Contain impact using bounded concurrency/retries, a controlled rollback or pausing unsafe replay as appropriate.
6. Reconcile durable state with external systems. Replay only known-safe logical operations through idempotency guards.
7. Verify backlog drain and business completion metrics; document cause, impact, corrective actions and prevention.

## Resilience decisions

| Pattern | When useful | Caution |
| --- | --- | --- |
| Request deadline | Downstream latency must not exhaust caller | Set end-to-end budget and propagate remaining time |
| Retry with jitter | Transient failures | Bound attempts; avoid retry storms and duplicate effects |
| Circuit breaker | Repeated dependency failures | Configure recovery probes and business fallback |
| Bulkhead | Isolation between workloads | Capacity allocation must reflect criticality |
| Dead-letter/quarantine | Non-recoverable messages | Requires review, safe replay and ownership |
| Reconciliation | Ambiguous distributed outcomes | Needs authoritative sources and a bounded backlog |

## Test strategy

- Unit-test state transitions and invalid inputs.
- Contract-test message versions and provider adapters.
- Integration-test outbox, duplicate consumption and database failures.
- Stub slow/time-out providers and inject failure after side effect.
- Load-test with realistic SKU skew, burst traffic and asynchronous backlog.
- Prove recovery by checking invariants after a deliberate interruption, not merely by observing a green health endpoint.

Return to the [portfolio index](../README.md).
