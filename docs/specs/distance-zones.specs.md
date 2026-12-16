# Destination Zone Multipliers

**As an online retailer, I want shipping costs adjusted by destination zone, so that more distant deliveries reflect their higher logistics costs.**

## Rules and Examples

### Rule: Must multiply the weight-based rate by the destination zone's multiplier to produce the zoned rate

The zone multiplier is applied **after** the weight step and **to the full weight-based rate** (tier base rate plus any over-20kg surcharge). The zoned rate is computed in `BigDecimal`, scale 2, `RoundingMode.HALF_UP`.

| Weight-based rate | Zone | Multiplier | Zoned rate |
|---|---|---|---|
| £4.99 (3kg) | Domestic | ×1.0 | £4.99 |
| £4.99 (3kg) | European | ×1.5 | £7.49 |
| £4.99 (3kg) | International | ×2.5 | £12.48 |
| £9.99 (22kg) | European | ×1.5 | £14.99 |

- The **Domestic** row is the counter-example: ×1.0 leaves the base rate unchanged — the zone step never *reduces* a cost.
- The **European** row shows HALF_UP rounding: £4.99 × 1.5 = £7.485 → £7.49.
- The **22kg European** row confirms the multiplier applies to the surcharge-inclusive rate (£8.99 base + £1.00 surcharge = £9.99, then ×1.5).

---

### Rule: Must reject an unknown or missing destination zone as a validation error

The destination zone is mandatory and must be one of the three known zones. Anything else — an unrecognised value, or no value at all — is rejected with a validation error; no default zone is assumed.

| Zone value | Outcome | Why |
|---|---|---|
| International | Accepted → ×2.5 applied | A known zone |
| LUNAR | Rejected (validation error) | Not a recognised zone |
| (missing or null) | Rejected (validation error) | Zone is required — no default |

The **LUNAR** and **missing** rows are the counter-examples: only the three defined zones are valid.

---

## Resolved decisions (for implementation)

- **Zone multipliers:** Domestic ×1.0, European ×1.5, International ×2.5.
- **Order:** zone multiplier is step 2 — applied to the full weight-based rate (base + surcharge) from the weight-tiers spec, before the free-shipping check.
- **Missing/null zone:** rejected as a validation error; no default to Domestic.
- **Error handling:** `GlobalExceptionHandler` in the `exception` package turns the rejection into a 400 with `{ "error": "<message>" }`.
- **Out of scope:** the free-shipping check (its own spec) and weight-tier base-rate calculation (weight-tiers spec).
