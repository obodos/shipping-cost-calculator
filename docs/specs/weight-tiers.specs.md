# Weight-Based Tiered Shipping

**As an online retailer, I want shipping cost base rate calculated from parcel weight using tiered pricing, so that heavier parcels are charged appropriately.**

## Rules and Examples

### Rule: Must set the base shipping rate from the parcel's weight tier, with tier boundaries lower-bound inclusive

A weight falling exactly on a boundary is charged at the *higher* tier.

| Weight (kg) | Base rate | Why |
|---|---|---|
| 0.50 | £2.99 | Under 1kg |
| 1.00 | £4.99 | Boundary — 1kg lands in the 1–5kg tier |
| 3.00 | £4.99 | 1–5kg |
| 5.00 | £8.99 | Boundary — 5kg lands in the 5–20kg tier |
| 12.00 | £8.99 | 5–20kg |
| 20.00 | £8.99 | Boundary — 20kg lands in the over-20kg tier, 0kg of surcharge |

The 1.00, 5.00 and 20.00 rows are the boundary counter-examples: a weight exactly on a boundary never falls to the lower tier.

---

### Rule: Must add £0.50 for every kg over 20kg on top of the £8.99 base, charged on the exact overage

The surcharge is £0.50 × (weight − 20), computed in `BigDecimal` and rounded to 2 decimal places HALF_UP. Part-kilograms are charged proportionally.

| Weight (kg) | Base | Surcharge | Total |
|---|---|---|---|
| 22.00 | £8.99 | £1.00 (2 × £0.50) | £9.99 |
| 22.50 | £8.99 | £1.25 (2.5 × £0.50) | £10.24 |
| 20.00 | £8.99 | £0.00 | £8.99 |

The 20.00 row is the counter-example: exactly at the threshold, zero kg over, so no surcharge is applied.

---

### Rule: Must accept only weights greater than 0kg and no more than 50kg

Weights outside this range are rejected as a validation error. The upper bound of 50kg is inclusive.

| Weight (kg) | Outcome | Why |
|---|---|---|
| 0.01 | Accepted → £2.99 | Smallest positive weight is valid |
| 50.00 | Accepted → £23.99 | Boundary — max accepted (£8.99 + 30 × £0.50) |
| 0.00 | Rejected (validation error) | Zero weight not allowed |
| −3.00 | Rejected (validation error) | Negative weight not allowed |
| 50.01 | Rejected (validation error) | Above the 50kg maximum |
| (missing or null) | Rejected (validation error) | Weight is required |

The 0.00, −3.00 and 50.01 rows are the counter-examples — the valid range is `0 < weight ≤ 50`.

---

## Resolved decisions (for implementation)

- **Fractional overage in the over-20kg tier:** charged on the exact overage, £0.50 × (weight − 20), `BigDecimal` scale 2, HALF_UP.
- **Maximum weight:** 50kg inclusive; weights above 50kg are rejected.
- **Error handling:** `GlobalExceptionHandler` in the `exception` package turns the rejection into a 400 with `{ "error": "<message>" }`.
- **Out of scope:** destination zone multipliers and free-shipping rules (covered by their own specs).
