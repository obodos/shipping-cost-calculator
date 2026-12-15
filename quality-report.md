# Quality Report

Date: 2026-12-15. Branch: `feature/shipping-cost-calculator-00` at `3159a0c`.
The spec-compliance and architecture reviews were static (nothing built or run by them). The full suite was run separately and passes (27 tests, 0 failures).

## Summary

| Step | Result |
|---|---|
| Spec compliance | `weight-tiers.specs.md`: 1 rule COVERED, 2 PARTIAL, 0 MISSING |
| Architecture | 0 violations, 2 warnings, 4 notes |
| Mutation analysis | Not run: no PIT report in `target/pit-reports/` or `build/reports/pitest/` |

| Spec rule | Status |
|---|---|
| Base rate by weight tier, boundaries lower-bound inclusive | PARTIAL: the 20.00kg boundary is only asserted in the surcharge test, not the tier test |
| £0.50 per kg over 20kg, on the exact overage | COVERED |
| Accept only 0 < weight <= 50 | PARTIAL: every example is tested, but the spec only says "validation error" while the tests also pin exact messages and the `{ "error": ... }` body |

## Violations

None.

## Warnings

1. **Business logic in the model layer.** `model/WeightTier.java:22-30` (`forWeight`) holds the tier-selection rule, against "models hold data, not logic". The 1kg and 5kg thresholds sit in the enum while 20kg and 50kg sit in `ShippingCostService`.
   Fix: move selection into the service (for example a private `tierFor`), keep `WeightTier` as an enum carrying its rate, and move `WeightTierTest` with it. Or record in CLAUDE.md that enums may own their classification.
2. **Assertions repeated across test tiers.** The same values are asserted in `WeightTiersAcceptanceIT`, `ShippingCostServiceTest`, `WeightTierTest` and `ShippingCostControllerTest` (for example the 0.50kg → £2.99 base rate, and the 22.00/22.50/20.00 surcharge matrix).
   Fix: keep the numeric matrix at the service/unit tier and trim the acceptance and controller tests to one case per rule plus the HTTP contract.

## Notes

3. **Undocumented error contract.** The `{ "error": "<message>" }` body and exact messages are tested but not stated in the spec or CLAUDE.md. Add them to the spec, or relax the tests.
4. **Other bad inputs have no tested 400 contract.** Malformed JSON, a non-numeric weight, an unknown zone, a null zone or a null body are not handled by the `InvalidWeightException` handler, so Spring's default 400 body (no `error` field) would appear. Untested and undocumented.
5. **HALF_UP rounding is untested.** No example needs rounding. A 20.01kg case (surcharge 0.005 → £0.01) would exercise it and should be added to the spec.
6. **Service-tier gaps for rejected weights.** `ShippingCostServiceTest` covers 0 and 50.01kg only: no negative, null, or 50.00kg boundary case at that tier (these are covered via acceptance tests).
7. **Test tiers.** `ShippingCostControllerTest` (`@WebMvcTest`, in `controller/`) is a third tier that CLAUDE.md does not define. Document it or fold it into `acceptance/`. `ShippingCostServiceTest` has no class-level `@DisplayName`.
8. **Validation placement.** Weight validation lives in the service; `ShippingRequest` has no Bean Validation annotations. Arguable, since these are business limits, but a `@NotNull` on `weightKg` is an option.
9. **Docs ahead of code.** CLAUDE.md names three specs that don't exist yet (`distance-zones`, `free-shipping`, `api-security`) and a breakdown shape (`zoneMultiplier`, `zonedRate`, `freeShippingApplied`) that differs from the current one (`baseRate`, `surcharge`). `DistanceZone` has only `DOMESTIC`, and `orderTotal` is accepted but unused. Expected at this stage. The processing order has only step 1, so no test can verify ordering yet.

Correction to one reviewer note: the `*IT` acceptance class **is** picked up by `./gradlew test`; its results appear in `build/test-results/test/` on every run.

## Conforming

Controller → service → model direction; no web types in the service or exception layers; `BigDecimal` with scale 2 and `HALF_UP`; `compareTo`/`isEqualByComparingTo` throughout; exact assertions with no tolerances; every example and counter-example in the spec has a matching assertion.
