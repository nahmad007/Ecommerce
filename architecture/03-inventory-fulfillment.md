# 03 · Inventory and fulfillment

[Portfolio index](../README.md) · Proposed reference design

## Objective

Make a useful stock promise without overselling, support shipping and store pickup, and recover inventory holds after checkout abandonment or cancellation.

## Inventory model

For a single SKU and node, a deliberately simplified model is:

```text
available = max(0, on_hand - committed - active_holds - safety_stock)
```

The meanings of on-hand, committed, holds and safety stock must be specified by the business. Real deployments also distinguish inbound supply, damaged stock, adjustments and reservation scopes; this formula is not a claim about any specific OMS product.

```mermaid
stateDiagram-v2
    [*] --> Requested
    Requested --> Held: atomic capacity check
    Requested --> Rejected: insufficient availability
    Held --> Committed: order confirmed
    Held --> Released: checkout cancelled
    Held --> Expired: hold deadline reached
    Committed --> Fulfilled: shipment or pickup
    Committed --> Released: allowed cancellation
    Rejected --> [*]
    Released --> [*]
    Expired --> [*]
    Fulfilled --> [*]
```

## Reservation contract

- Request: reservation ID/idempotency key, SKU, node, quantity, requested expiry.
- Validate positive quantity and scope; check an existing key before applying effects.
- Atomically validate capacity and create hold. Avoid read-then-write without a concurrency guard.
- A release or expiry must be idempotent, and transition guards must prevent both committing and expiring the same hold.
- Use a durable reconciliation process to find expired, orphaned or inconsistent reservations.

For a relational store, one option is a transaction with a conditional row update and unique reservation ID. Alternatives include optimistic version checks or partitioning updates by inventory key. Choose based on contention, transaction boundaries and recovery requirements.

## Sourcing and store pickup

First filter nodes by capability, geography, operating constraints and stock promise. Then rank eligible candidates by cost, service promise, split-shipment policy and business priority.

Example: an order has two units of SKU A. Node 1 has one unit and next-day service; node 2 has two units and two-day service. If ship-complete is mandatory, node 2 may be the only eligible single-node option. If split is allowed, compare total cost and promise rather than blindly selecting the closest store.

A short pick invalidates a fulfillment promise. Model the rejection, reconcile stock, release/reallocate as policy allows and communicate the revised promise. Do not assume that every store or carrier integration supports the same cancellation window.

## Engineering trade-offs

| Approach | Benefit | Risk/cost |
| --- | --- | --- |
| Database row lock/conditional update | Clear atomic capacity invariant | Hot keys can contend |
| Availability cache for browse | Fast read-heavy traffic | Stale stock cannot guarantee a reservation |
| Asynchronous stock projections | Scale read models | Delayed updates and reconciliation |
| Safety stock | Buffer uncertainty | Lower available-to-promise quantity |

## Hands-on lab

The [Java reservation example](../labs/inventory-reservation/README.md) illustrates atomicity and duplicate requests on a single process. Extend it with durable storage, expiry, multiple SKU/node keys, and transaction-race tests before considering a distributed service.

Next: [Payments and returns](04-payments-returns.md).
