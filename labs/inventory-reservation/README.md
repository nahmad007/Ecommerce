# Inventory reservation concurrency lab

[Portfolio index](../../README.md) · AI-assisted learning reference, not production code

## What this demonstrates

A deliberately small Java service models limited stock in a **single process**. Its synchronized critical section covers the availability check, creation of a reservation, and state mutation. Repeating an identical reservation returns its original decision; reusing a key for a different quantity is rejected. Release is idempotent and returns held stock exactly once.

## Run

From this directory with JDK 21:

```sh
java InventoryReservationLab.java
```

No external dependencies are needed. The self-test checks sequential behavior and launches 80 competing tasks against 25 units of stock; exactly 25 unique reservations succeed, and availability remains zero.

## What to investigate next

- Move state to a durable database with a transaction and unique constraint.
- Compare optimistic locking and conditional updates under hot-key contention.
- Add SKU/node ownership, expiry and commit/release transitions.
- Define API idempotency, expired-key retention and replay policy.
- Add process-crash recovery and distributed integration tests.

This uses a single JVM lock; it does **not** provide cross-instance atomicity, persistence, expiry, fairness guarantees or a production distributed architecture. Its purpose is to make the invariant and concurrency behavior easy to inspect and extend.
