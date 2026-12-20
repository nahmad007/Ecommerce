# 02 · Event-driven order orchestration

[Portfolio index](../README.md) · Proposed reference design

## Objective

Decouple checkout acceptance from downstream order creation while preserving durable order intent, traceability and correct state transitions. Acknowledgement means the intake service has persisted the request; it does not mean fulfillment has started.

```mermaid
sequenceDiagram
    participant C as Checkout
    participant I as Intake API
    participant D as Database
    participant R as Outbox relay
    participant K as Event broker
    participant W as Order worker
    C->>I: Submit order + idempotency key
    I->>D: Commit intent + outbox record
    I-->>C: 202 Accepted + order reference
    R->>D: Read unpublished outbox
    R->>K: Publish OrderAccepted
    K->>W: Deliver (possibly more than once)
    W->>W: Deduplicate + validate transition
    W->>D: Persist processing outcome
    W-->>K: Acknowledge after durable outcome
```

The diagram is logical: the worker has its own durable state store when deployed as a separate service. It must not update another service's private tables.

## Example event contract

```json
{
  "eventId": "evt-1001",
  "eventType": "OrderAccepted",
  "schemaVersion": 1,
  "orderId": "ORD-42",
  "aggregateVersion": 1,
  "correlationId": "checkout-42",
  "occurredAt": "2026-01-01T10:00:00Z",
  "payload": { "channel": "WEB", "currency": "INR" }
}
```

This is a synthetic JSON envelope to explain the contract; an implementation may use Avro with a compatibility policy. Avoid placing personal or payment information in broad-consumer events.

## Ordering, delivery and processing

- Partition order lifecycle events by order identifier when using a partitioned log. Ordering is meaningful for a single partition; it is not a global transaction across services.
- Record processed event identifiers in the same local transaction as business effects. An idempotency key identifies logical requests; do not silently accept reuse with a mismatched payload.
- Use aggregate versions or state-transition guards to detect stale or unexpected events. Where prerequisites are missing, defer or reconcile rather than assuming message arrival order.
- Commit consumption progress only after the durable outcome. A crash after commit and before acknowledgement can lead to redelivery.
- Use bounded retries with backoff and jitter for transient failures; quarantine permanent failures with sufficient correlation metadata and sanitized error context.
- Replay through the same idempotency checks. An operator must understand whether a message failed before or after external side effects.

## Decision log

| Choice | Benefit | Cost |
| --- | --- | --- |
| Durable acceptance and outbox | No accepted order lost due to a subsequent broker outage | Outbox lag and cleanup |
| Orchestrated order workflow | Clear responsibility for compensations | Coordinator availability and state management |
| At-least-once delivery plus idempotency | Recovery with realistic external side effects | Deduplication storage and retention |
| Separate public/private payload contracts | Minimize unnecessary personal-data exposure | Versioning and access-policy complexity |

## Verification scenarios

| Scenario | Expected invariant |
| --- | --- |
| Duplicate order submission | One logical order for one key and matching payload |
| Relay crashes after publish | Duplicate event causes no duplicate transition |
| Worker crashes after local commit | Redelivery is safe |
| Provider timeout after side effect | Reconcile outcome before retrying action |
| Incompatible schema | Halt or quarantine; no silent data loss |

Next: [Inventory and fulfillment](03-inventory-fulfillment.md).
