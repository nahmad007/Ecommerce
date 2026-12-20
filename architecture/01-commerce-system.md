# 01 · Commerce system architecture

[Portfolio index](../README.md) · Proposed reference design

## Problem and requirements

A retailer sells via web, mobile and physical stores. The shopper needs an accurate promise, checkout must accept orders without lengthy downstream dependencies, and stores/warehouses must be able to fulfill, reject or return items. Operations needs traceability and recovery.

Illustrative sizing assumptions (not production measurements): 100 orders/s at peak; 5 inventory queries per order; 3 items per order; 20% headroom in capacity planning. This implies a starting workload of 500 availability requests/s and 300 order-line writes/s before retries, background traffic or cache effects. Validate using load tests rather than treating these estimates as capacity guarantees.

## Context and boundaries

```mermaid
flowchart TB
    C["Digital & store channels"] --> G["API gateway"]
    G --> A["Availability API"]
    G --> O["Order intake API"]
    A --> I[("Inventory state")]
    O --> D[("Order database + outbox")]
    D --> R["Outbox relay"]
    R --> B["Event backbone"]
    B --> W["Order workflow"]
    W --> F["Fulfillment adapter"]
    W --> P["Payment adapter"]
    F --> N["Store / warehouse systems"]
    P --> PSP["Payment service provider"]
    B --> Q["Read models & operations"]
```

## Data ownership

| Domain | Authoritative responsibility | External contract |
| --- | --- | --- |
| Catalog | Product identifiers and selling metadata | Product lookup/change |
| Inventory | Availability, holds, adjustments | Query, reserve, release |
| Order | Order intent, line state, transition history | Accept, query, cancel |
| Fulfillment | Allocation and execution status | Allocation, ship, pickup |
| Payment | Authorizations, captures, refunds and references | Payment operations |
| Operational views | Derived query models only | Search and audit views |

Services own their writable state. Cross-service reads use a contract or derived view rather than sharing write access to another service's tables. The order workflow coordinates transitions but does not become authoritative for the inventory ledger or payment provider's settlement records.

## Selected design decisions

| Decision | Why | Trade-off |
| --- | --- | --- |
| Synchronous availability and reservation | Shopper needs a checkout decision | Requires strict timeouts and a clear failure response |
| Durable asynchronous order intake | External order processing need not block checkout | Accepted is not the same as created/fulfilled |
| Transactional outbox | Commit order intent and publish intent together | Relay must handle duplicate publication |
| Domain-specific read models | Operational search without cross-service joins | Models are eventually consistent |
| Workflow state machine | Explicit transitions and retry/compensation policy | Requires durable state and reconciliation |

## Risk and verification

- Simulate checkout timeout with a successful downstream hold; repeat using the same idempotency key and inspect one resulting hold.
- Confirm accepted orders remain durable when the event broker is unavailable.
- Verify duplicate and out-of-order fulfillment events cannot regress a completed line.
- Load-test hot SKU traffic, slow downstream responses and retry amplification.
- Measure checkout latency percentiles, backlog age and time to recovery. Define actual SLOs with product and operations teams before production.

Next: [Event-driven order orchestration](02-order-orchestration.md).
