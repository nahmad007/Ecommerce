# Commerce Engineering & System Design

An original, vendor-neutral learning portfolio for designing reliable omnichannel commerce systems. It explores the architectural decisions behind a storefront-to-fulfillment journey, from inventory reservation to payment and operational recovery.

This is an **AI-assisted reference portfolio and study workbench**, not production client code or a claim of independently completed client projects. All scenarios, identifiers, loads and data are illustrative. The designs deliberately avoid proprietary IBM Sterling OMS APIs, implementation details and customer configurations.

## Explore the architecture

| Reference design | Engineering question |
| --- | --- |
| [01 · Commerce system architecture](architecture/01-commerce-system.md) | How do we separate domain ownership while keeping checkout responsive? |
| [02 · Event-driven order orchestration](architecture/02-order-orchestration.md) | How do we handle duplicate events, delayed consumers and recovery? |
| [03 · Inventory and fulfillment](architecture/03-inventory-fulfillment.md) | How do we prevent overselling and select eligible fulfillment nodes? |
| [04 · Payments and returns](architecture/04-payments-returns.md) | How do we reconcile partial shipments, captures and refunds? |
| [05 · Reliability and observability](architecture/05-reliability.md) | How do we detect, diagnose and safely recover from distributed failures? |

## Executable learning example

[Inventory reservation concurrency lab](labs/inventory-reservation/README.md) — an in-memory Java 21 example with deterministic assertions and a concurrent contention test. This deliberately small implementation illustrates atomic reservation and idempotency; it is not a distributed production service.

## Proposed system at a glance

```mermaid
flowchart LR
    Storefront["Commerce channels"] --> Checkout["Checkout API"]
    Checkout --> Inventory["Availability & reservation"]
    Checkout --> Orders["Order intake"]
    Orders --> Events["Event backbone"]
    Events --> OMS["Order orchestration"]
    OMS --> Sourcing["Sourcing & fulfillment"]
    Sourcing --> Nodes["Stores / warehouses"]
    OMS --> Payment["Payment coordination"]
    OMS --> Returns["Returns"]
    Events --> Views["Operational read models"]
    Nodes --> Events
    Payment --> Events
```

## Learning sequence

1. Review requirements, boundaries and data ownership.
2. Trace both the happy path and failure scenarios.
3. Run the Java lab; change the concurrency and reservation inputs.
4. Record alternative decisions and trade-offs.
5. Extend the example into independently developed services with persistence, API contracts, integration tests and CI.

See the [author's professional profile](https://github.com/nahmad007) and [LinkedIn](https://www.linkedin.com/in/nadeem-ahmad/).

## Author

Nadeem Ahmad — IBM Sterling OMS, Java and commerce engineering professional. [Professional website](https://nahmad007.github.io/) | [GitHub profile](https://github.com/nahmad007) | [LinkedIn](https://www.linkedin.com/in/nadeem-ahmad/)
