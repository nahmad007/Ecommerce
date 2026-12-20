# 04 · Payments and returns

[Portfolio index](../README.md) · Proposed reference design

## Objective

Coordinate payment authorization, shipment-based capture and refund while keeping monetary operations auditable and safe under duplicate events or ambiguous provider outcomes.

An illustrative order totals INR 1,200. Two independent shipments have eligible capture amounts of INR 700 and INR 500. The example ignores taxes, shipping allocation, discounts and provider-specific constraints; those require additional business rules.

```mermaid
sequenceDiagram
    participant O as Order workflow
    participant P as Payment coordinator
    participant X as Payment provider
    participant L as Payment ledger
    O->>P: Authorize 1200
    P->>X: Authorization request
    X-->>P: Authorization reference
    P->>L: Record authorization
    O->>P: Shipment A confirmed (700)
    P->>X: Capture with shipment-specific key
    X-->>P: Capture A result
    P->>L: Record capture A
    O->>P: Shipment B confirmed (500)
    P->>X: Capture with distinct key
    X-->>P: Capture B result
    P->>L: Record capture B
    O->>P: Approved return (200)
    P->>X: Refund with return-specific key
    X-->>P: Refund result
    P->>L: Record refund
```

## Invariants and ownership

- Monetary amounts use exact minor units or fixed-precision decimals, not floating point.
- Capture should never exceed the permitted authorized amount for the applicable payment instrument and authorization lifecycle.
- Refund cannot exceed eligible captured value after prior successful refunds.
- A shipment, capture and return have stable business identifiers, plus distinct logical operation keys.
- Maintain an internal ledger of requested, pending, confirmed and failed operations; reconcile with provider records.
- Provider tokens and references, not raw card details, flow through the order system. Keep sensitive payment data out of logs and events.

## Failure handling

| Situation | Response |
| --- | --- |
| Duplicate shipment confirmation | Same logical capture key; no additional capture |
| Timeout after provider receives request | Mark outcome unknown; query/reconcile before retry |
| Authorization expires before second shipment | Use approved reauthorization/payment-policy path; do not assume automatic success |
| Return cancelled before refund | Guard return state and avoid issuing refund |
| Return cancelled after refund succeeds | Do not silently reverse; use defined financial exception handling |

## Test plan

1. Verify the example captures 700 + 500 and no more.
2. Send shipment A twice: captured total remains unchanged.
3. Simulate a provider timeout with a successful capture: reconciliation must preserve one operation.
4. Request a refund greater than remaining captured amount: reject according to policy.
5. Test partial cancellation and split payment instruments using clearly specified allocation rules.

Next: [Reliability and observability](05-reliability.md).
