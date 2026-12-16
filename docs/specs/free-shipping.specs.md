# Free Shipping for Qualifying Domestic and European Orders

**As an online retailer, I want to offer free shipping on qualifying domestic and European orders, so that I can incentivise larger purchases.**

## Rules and Examples

### Rule: Must charge £0.00 shipping when a domestic or European order's total is £50.00 or more

The check is step 3, after the weight rate and the zone multiplier. It compares the submitted `orderTotal` directly with £50.00. Shipping is never added to the total.

| Zone | Order total | Zoned rate (3kg) | Free shipping applied | Total cost |
|---|---|---|---|---|
| Domestic | £80.00 | £4.99 | Yes | £0.00 |
| Domestic | £50.00 (boundary) | £4.99 | Yes | £0.00 |
| Domestic | £49.99 (boundary) | £4.99 | No | £4.99 |
| European | £80.00 | £7.49 | Yes | £0.00 |
| European | £50.00 (boundary) | £7.49 | Yes | £0.00 |
| European | £49.99 (boundary) | £7.49 | No | £7.49 |

The £50.00 and £49.99 rows are the boundary. The threshold is inclusive, and one penny below it pays in full.

---

### Rule: Must never give free shipping to international orders

| Zone | Order total | Free shipping applied | Total cost (3kg) |
|---|---|---|---|
| International | £200.00 | No | £12.48 |

The order total never changes the outcome for the international zone.

---

### Rule: Must show the free-shipping decision in the response breakdown

- **Example:** The one where a qualifying £80.00 domestic order returns `totalCost` £0.00 and `freeShippingApplied: true`. The breakdown still shows the `baseRate` and `zonedRate` that would have applied.
- **Counter-example:** The one where a £40.00 domestic order returns `freeShippingApplied: false` and `totalCost` equal to the zoned rate.

---

### Rule: Must reject a missing or negative `orderTotal` as a validation error

`orderTotal` is mandatory on every request, with no default. £0.00 is valid and doesn't qualify.

| Order total | Outcome |
|---|---|
| £80.00 | Accepted |
| £0.00 | Accepted, doesn't qualify |
| −£1.00 | Rejected (400) |
| (missing or null) | Rejected (400) |

The negative and missing rows are the counter-examples.

---

## Resolved decisions (for implementation)

- **Order total:** the value as submitted by the caller. The service compares it with £50.00 and doesn't adjust for shipping, tax or discounts.
- **Threshold:** inclusive (≥ £50.00), domestic and European only.
- **Order:** the free-shipping check is step 3, after the weight rate and zone multiplier.
- **Validation:** missing or negative `orderTotal` returns 400. There is no default.
- **Error messages:** the 400 body is `{ "error": "<message>" }` with "Order total is required" for a missing or null `orderTotal`, and "Order total must not be negative" for a negative one.
- **Error handling:** `GlobalExceptionHandler` in the `exception` package turns the rejection into a 400 with `{ "error": "<message>" }`.
- **Out of scope:** discounts, tax, currencies other than GBP, and the weight-tier and zone calculations. These are covered by their own specs.
