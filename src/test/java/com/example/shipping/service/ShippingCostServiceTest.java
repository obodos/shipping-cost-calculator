package com.example.shipping.service;

import com.example.shipping.exception.InvalidOrderTotalException;
import com.example.shipping.exception.InvalidWeightException;
import com.example.shipping.exception.InvalidZoneException;
import com.example.shipping.model.DistanceZone;
import com.example.shipping.model.RateTable;
import com.example.shipping.model.ShippingCost;
import com.example.shipping.model.ShippingRequest;
import com.example.shipping.model.WeightTier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Weight-based shipping cost calculation")
class ShippingCostServiceTest {

    private final ShippingCostService service = new ShippingCostService();

    @ParameterizedTest(name = "The one where {0}kg weighs in at the base rate of £{1}")
    @CsvSource({
            "0.50,  2.99",   // under 1kg
            "1.00,  4.99",   // boundary: 1kg lands in 1–5kg tier
            "3.00,  4.99",   // 1–5kg
            "5.00,  8.99",   // boundary: 5kg lands in 5–20kg tier
            "12.00, 8.99",   // 5–20kg
            "20.00, 8.99",   // boundary: 20kg is still the 5–20kg base rate
    })
    void baseRateComesFromTheParcelsWeightTier(String weightKg, String expectedBaseRate) {
        ShippingCost cost = service.calculate(new ShippingRequest(
                new BigDecimal(weightKg), DistanceZone.DOMESTIC, new BigDecimal("10.00")));

        assertThat(cost.breakdown().baseRate()).isEqualByComparingTo(expectedBaseRate);
    }

    @ParameterizedTest(name = "The one where {0}kg has surcharge £{1} and total £{2}")
    @CsvSource({
            "22.00, 1.00, 9.99",   // 2kg over: 2 × £0.50 = £1.00
            "20.00, 0.00, 8.99",   // counter-example: at the threshold, no surcharge
            "22.50, 1.25, 10.24",  // part-kilograms charged proportionally
            "20.01, 0.01, 9.00",   // 0.005 rounds HALF_UP to 0.01
    })
    void over20KgSurchargeIsAddedToBaseRate(String weightKg, String expectedSurcharge, String expectedTotal) {
        ShippingCost cost = service.calculate(new ShippingRequest(
                new BigDecimal(weightKg), DistanceZone.DOMESTIC, new BigDecimal("10.00")));

        assertThat(cost.breakdown().surcharge()).isEqualByComparingTo(expectedSurcharge);
        assertThat(cost.totalCost()).isEqualByComparingTo(expectedTotal);
    }

    @ParameterizedTest(name = "The one where {0}kg is accepted and costs £{1}")
    @CsvSource({
            "0.01,  2.99",    // smallest positive weight is valid
            "50.00, 23.99",   // boundary: max accepted (£8.99 + 30 × £0.50)
    })
    void validBoundaryWeightsAreAccepted(String weightKg, String expectedTotal) {
        ShippingCost cost = service.calculate(new ShippingRequest(
                new BigDecimal(weightKg), DistanceZone.DOMESTIC, new BigDecimal("10.00")));

        assertThat(cost.totalCost()).isEqualByComparingTo(expectedTotal);
    }

    @ParameterizedTest(name = "The one where {0}kg is rejected with \"{1}\"")
    @CsvSource({
            "0.00,  Weight must be greater than 0kg",
            "-3.00, Weight must be greater than 0kg",
            "50.01, Weight must be no more than 50kg",
    })
    void outOfBoundsWeightsAreRejected(String weightKg, String expectedMessage) {
        assertThatThrownBy(() -> service.calculate(new ShippingRequest(
                new BigDecimal(weightKg), DistanceZone.DOMESTIC, new BigDecimal("10.00"))))
                .isInstanceOf(InvalidWeightException.class)
                .hasMessage(expectedMessage);
    }

    @ParameterizedTest(name = "The one where {0}kg {1}: zoned rate £{2}")
    @CsvSource({
            "3.00,  DOMESTIC,      4.99",   // ×1.0 — counter-example: Domestic leaves the rate unchanged
            "3.00,  EUROPEAN,      7.49",   // ×1.5, £4.99 × 1.5 = £7.485 → £7.49 HALF_UP
            "3.00,  INTERNATIONAL, 12.48",  // ×2.5
            "22.00, EUROPEAN,      14.99",  // ×1.5 on surcharge-inclusive rate: £8.99+£1.00=£9.99 → £14.985 → £14.99
    })
    void zoneMultiplierAppliedToWeightBasedRate(String weightKg, DistanceZone zone, String expectedZonedRate) {
        ShippingCost cost = service.calculate(new ShippingRequest(
                new BigDecimal(weightKg), zone, new BigDecimal("10.00")));

        assertThat(cost.breakdown().zonedRate()).isEqualByComparingTo(expectedZonedRate);
        assertThat(cost.totalCost()).isEqualByComparingTo(expectedZonedRate);
    }

    @Test
    @DisplayName("The one where a missing zone is rejected with \"Zone is required\"")
    void missingZoneIsRejected() {
        assertThatThrownBy(() -> service.calculate(new ShippingRequest(
                new BigDecimal("3.00"), null, new BigDecimal("10.00"))))
                .isInstanceOf(InvalidZoneException.class)
                .hasMessage("Zone is required");
    }

    @Test
    @DisplayName("The one where a missing weight is rejected with \"Weight is required\"")
    void missingWeightIsRejected() {
        assertThatThrownBy(() -> service.calculate(new ShippingRequest(
                null, DistanceZone.DOMESTIC, new BigDecimal("10.00"))))
                .isInstanceOf(InvalidWeightException.class)
                .hasMessage("Weight is required");
    }

    @ParameterizedTest(name = "The one where a {0} 3kg order of £{1} costs £{2} (freeShippingApplied={3})")
    @CsvSource({
            "DOMESTIC, 80.00, 0.00, true",   // normal case — above threshold
            "DOMESTIC, 50.00, 0.00, true",   // boundary — exactly at threshold: qualifies
            "DOMESTIC, 49.99, 4.99, false",  // boundary — one penny below: pays full zoned rate
            "EUROPEAN, 80.00, 0.00, true",
            "EUROPEAN, 50.00, 0.00, true",
            "EUROPEAN, 49.99, 7.49, false",
    })
    void domesticOrEuropeanOrderAtOrAboveThresholdGetsFreeShipping(
            DistanceZone zone, String orderTotal, String expectedTotalCost, boolean expectedFreeShippingApplied) {
        ShippingCost cost = service.calculate(new ShippingRequest(
                new BigDecimal("3.00"), zone, new BigDecimal(orderTotal)));

        assertThat(cost.totalCost()).isEqualByComparingTo(expectedTotalCost);
        assertThat(cost.breakdown().freeShippingApplied()).isEqualTo(expectedFreeShippingApplied);
    }

    @Test
    @DisplayName("The one where a missing order total is rejected with \"Order total is required\"")
    void missingOrderTotalIsRejected() {
        assertThatThrownBy(() -> service.calculate(new ShippingRequest(
                new BigDecimal("3.00"), DistanceZone.DOMESTIC, null)))
                .isInstanceOf(InvalidOrderTotalException.class)
                .hasMessage("Order total is required");
    }

    @Test
    @DisplayName("The one where a negative order total is rejected with \"Order total must not be negative\"")
    void negativeOrderTotalIsRejected() {
        assertThatThrownBy(() -> service.calculate(new ShippingRequest(
                new BigDecimal("3.00"), DistanceZone.DOMESTIC, new BigDecimal("-1.00"))))
                .isInstanceOf(InvalidOrderTotalException.class)
                .hasMessage("Order total must not be negative");
    }

    @Test
    @DisplayName("The one where an international 3kg order of £200.00 still costs £12.48")
    void internationalOrdersNeverGetFreeShipping() {
        ShippingCost cost = service.calculate(new ShippingRequest(
                new BigDecimal("3.00"), DistanceZone.INTERNATIONAL, new BigDecimal("200.00")));

        assertThat(cost.totalCost()).isEqualByComparingTo("12.48");
        assertThat(cost.breakdown().freeShippingApplied()).isFalse();
    }

    @Test
    @DisplayName("The one where the rate table lists every tier, every zone and the free-shipping threshold")
    void rateTableListsEveryRate() {
        RateTable rates = service.rateTable();

        assertThat(rates.weightTiers()).hasSize(3);
        assertThat(rates.weightTiers().get(WeightTier.UNDER_1KG)).isEqualByComparingTo("2.99");
        assertThat(rates.weightTiers().get(WeightTier.FROM_1KG)).isEqualByComparingTo("4.99");
        assertThat(rates.weightTiers().get(WeightTier.FROM_5KG)).isEqualByComparingTo("8.99");
        assertThat(rates.zoneMultipliers()).hasSize(3);
        assertThat(rates.zoneMultipliers().get(DistanceZone.DOMESTIC)).isEqualByComparingTo("1.0");
        assertThat(rates.zoneMultipliers().get(DistanceZone.EUROPEAN)).isEqualByComparingTo("1.5");
        assertThat(rates.zoneMultipliers().get(DistanceZone.INTERNATIONAL)).isEqualByComparingTo("2.5");
        assertThat(rates.freeShippingThreshold()).isEqualByComparingTo("50.00");
    }
}
