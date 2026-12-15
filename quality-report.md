# Quality Report

Date: 2026-12-15. Branch: `feature/shipping-cost-calculator-00`, last commit `3159a0c` plus uncommitted warning fixes.
The spec-compliance and architecture reviews were static, run against `3159a0c`. The fixes below were made afterwards and were **not re-reviewed by the agents**; their status here comes from the code changes and a passing full suite (23 tests, 0 failures, run with `--rerun-tasks`).

## Summary

| Step | Result at review | Current status |
|---|---|---|
| Spec compliance | 1 rule COVERED, 2 PARTIAL, 0 MISSING | Rule 1 gap closed (20.00kg now in the service tier-boundary test); rule 3 still PARTIAL (error contract not in the spec) |
| Architecture | 0 violations, 2 warnings, 4 notes | 0 violations, 0 warnings, notes 3-9 below still open or partly resolved |
| Mutation analysis | Not run: no PIT report in `target/pit-reports/` or `build/reports/pitest/` | Unchanged |

| Spec rule | Status |
|---|---|
| Base rate by weight tier, boundaries lower-bound inclusive | COVERED: all boundaries (1, 5, 20kg) asserted in `ShippingCostServiceTest`; 3.00kg asserted over HTTP |
| £0.50 per kg over 20kg, on the exact overage | COVERED, now including a HALF_UP case (20.01kg → £0.01) |
| Accept only 0 < weight <= 50 | PARTIAL: every example is tested, but the spec only says "validation error" while the tests also pin exact messages and the `{ "error": ... }` body |

## Violations

None.

## Warnings

None open. Both were fixed:

1. ~~Business logic in the model layer.~~ **Fixed.** `WeightTier` is now an enum holding only each tier's rate. Tier selection moved to `ShippingCostService.tierFor`, alongside the 20kg and 50kg thresholds. `WeightTierTest` was deleted with the method it tested; its cases now run through the service.
2. ~~Assertions repeated across test tiers.~~ **Fixed.** The full numeric matrix lives in `ShippingCostServiceTest`. `WeightTiersAcceptanceIT` keeps one case per rule plus the 400 contract (3.00kg base rate, 22.50kg surcharge, 50.00kg accepted, 0.00kg / 50.01kg / missing weight rejected). `ShippingCostControllerTest` was deleted because its two tests duplicated the acceptance tests.

## Notes

3. **Undocumented error contract. Open.** The `{ "error": "<message>" }` body and exact messages are tested but not stated in the spec or CLAUDE.md. Add them to the spec, or relax the tests.
4. **Other bad inputs have no tested 400 contract. Open.** Malformed JSON, a non-numeric weight, an unknown zone, a null zone or a null body are not handled by the `InvalidWeightException` handler, so Spring's default 400 body (no `error` field) would appear. Untested and undocumented.
5. ~~HALF_UP rounding is untested.~~ **Resolved in tests.** `ShippingCostServiceTest` now covers 20.01kg (surcharge 0.005 → £0.01). The spec still has no rounding example.
6. ~~Service-tier gaps for rejected weights.~~ **Resolved.** The service tests now cover 0, -3.00, 50.01 and null weight (each with its exact message) and the 0.01kg and 50.00kg valid boundaries.
7. ~~Third test tier.~~ **Resolved.** `ShippingCostControllerTest` and its `controller/` test package are gone; only `acceptance/` and `service/` remain. `ShippingCostServiceTest` now has a class-level `@DisplayName`.
8. **Validation placement. Open, arguable.** Weight validation lives in the service; `ShippingRequest` has no Bean Validation annotations. A `@NotNull` on `weightKg` is an option.
9. **Docs ahead of code. Open, expected at this stage.** CLAUDE.md names three specs that don't exist yet (`distance-zones`, `free-shipping`, `api-security`) and a breakdown shape (`zoneMultiplier`, `zonedRate`, `freeShippingApplied`) that differs from the current one (`baseRate`, `surcharge`). `DistanceZone` has only `DOMESTIC`, and `orderTotal` is accepted but unused. The processing order has only step 1, so no test can verify ordering yet.

Correction to one reviewer note: the `*IT` acceptance class **is** picked up by `./gradlew test`; its results appear in `build/test-results/test/` on every run.

## Conforming

Controller → service → model direction; models hold data only; no web types in the service or exception layers; `BigDecimal` with scale 2 and `HALF_UP`; `compareTo`/`isEqualByComparingTo` throughout; exact assertions with no tolerances; every example and counter-example in the spec has a matching assertion.
