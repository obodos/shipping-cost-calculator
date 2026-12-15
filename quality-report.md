# Quality Report

Date: 2026-12-15. Branch: `feature/shipping-cost-calculator-00`. Reviews re-run against `2d179fd`; acceptance rows restored afterwards (see "Since the re-review").
Both reviews were static (nothing built or run by the agents). The full suite was run separately and passes (33 tests, 0 failures, `--rerun-tasks`).

## Summary

| Step | Result |
|---|---|
| Spec compliance | `weight-tiers.specs.md`: 0 rules COVERED, 3 PARTIAL, 0 MISSING at `2d179fd`; the acceptance gaps behind the PARTIALs are now closed (see below) |
| Architecture | 0 violations, 2 warnings, 4 notes |
| Mutation analysis | Not run: no PIT report in `target/pit-reports/` or `build/reports/pitest/` |

## Since the re-review

The spec-compliance re-review rated all three rules PARTIAL because the dedupe in `2d179fd` removed spec examples from the acceptance tier (1.00/5.00/20.00kg base-rate boundaries, 22.00kg and 20.00kg surcharge, 0.01kg accepted, -3.00kg and null weight rejected). Those rows are restored in `WeightTiersAcceptanceIT`, so every example in the spec has an HTTP-level test again. This has **not** been re-reviewed by the agent; the status comes from the code and the passing suite.

| Spec rule | Status |
|---|---|
| Base rate by weight tier, boundaries lower-bound inclusive | COVERED at both tiers (all six spec rows) |
| £0.50 per kg over 20kg, on the exact overage | COVERED at both tiers, plus a service-level HALF_UP case (20.01kg → £0.01) |
| Accept only 0 < weight <= 50 | COVERED at both tiers; the spec itself only says "validation error", while tests also pin exact messages and the `{ "error": ... }` body |

## Violations

None.

## Warnings

1. **Assertions repeated across test tiers (accepted trade-off).** The acceptance and service tests assert the same values (base-rate matrix, surcharge cases, boundaries, rejection messages), against CLAUDE.md's "don't duplicate assertions across tiers". The restored acceptance rows reintroduce this on purpose, because CLAUDE.md also requires every spec example to have an acceptance test and the spec compliance review flagged their absence. The two reviewers conflict; the decision was to favour the spec. Revisit if the duplication becomes a maintenance cost.
2. **Documented features not built.** `DistanceZone` has only `DOMESTIC`; `zone` and `orderTotal` are accepted but ignored; the zone multiplier and free-shipping steps are missing; and the breakdown (`baseRate`, `surcharge`) differs from CLAUDE.md's `zoneMultiplier`, `zonedRate`, `freeShippingApplied`. Feature incompleteness and contract drift, not a layer violation. CLAUDE.md or the spec needs updating when those steps land (the surcharge is not in the documented processing order).

## Notes

3. **Error handling for other bad input. Open.** The controller maps only `InvalidWeightException`. Malformed JSON, a non-numeric weight, an unknown or null zone, or a null body get Spring's default 400 (no `error` field). Untested and undocumented.
4. **Undocumented error contract. Open.** The `{ "error": "<message>" }` body and exact messages are tested but not in the spec or CLAUDE.md.
5. **Validation placement. Open, arguable.** Weight validation lives in the service; the controller has no `@Valid` and `ShippingRequest` has no constraint annotations. Null `zone` and `orderTotal` are unvalidated; this will matter when free shipping lands.
6. **Handler placement and naming. Open.** The `@ExceptionHandler` sits in the controller; move it to a `@RestControllerAdvice` if more controllers or exceptions arrive. `rejectInvalidRequest` is generic while it handles only `InvalidWeightException`.
7. **Tier boundaries split across layers. Open, minor.** The 1kg/5kg thresholds are constants in the service while the rates are in the `WeightTier` enum. Acceptable because models hold no logic.
8. **Response shape not asserted exactly. Open.** No acceptance test checks the exact breakdown field set.
9. **Cosmetic.** `*IT` naming and an empty `contextLoads` smoke test (`ShippingApplicationTests`). The `*IT` class **is** picked up by `./gradlew test`, which both reviewers asked to confirm.

## Resolved earlier

Tier selection moved from `WeightTier` to `ShippingCostService.tierFor`; `WeightTier` is data only. `ShippingCostControllerTest` and `WeightTierTest` removed (the third test tier is gone). HALF_UP rounding and service-tier rejection cases (0, -3.00, 50.01, null) are tested.

## Conforming

Controller → service → model direction; the controller only delegates and maps the exception; models hold data only; no web types in the service or exception layers; `BigDecimal` with scale 2 and `HALF_UP`; `compareTo`/`isEqualByComparingTo` throughout; exact assertions with no tolerances; each test in the right tier and directory.
