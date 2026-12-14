package com.example.shipping.service;

import com.example.shipping.model.DistanceZone;
import com.example.shipping.model.ShippingCost;
import com.example.shipping.model.ShippingRequest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class ShippingCostServiceTest {

    private final ShippingCostService service = new ShippingCostService();

    @Test
    @DisplayName("The one where a 0.50kg domestic parcel has a base rate of £2.99")
    void baseRateComesFromTheParcelsWeightTier() {
        ShippingCost cost = service.calculate(new ShippingRequest(
                new BigDecimal("0.50"), DistanceZone.DOMESTIC, new BigDecimal("10.00")));

        assertThat(cost.breakdown().baseRate()).isEqualByComparingTo("2.99");
    }

    @ParameterizedTest(name = "The one where {0}kg has surcharge £{1} and total £{2}")
    @CsvSource({
            "22.00, 1.00, 9.99",   // 2kg over: 2 × £0.50 = £1.00
            "20.00, 0.00, 8.99",   // counter-example: at the threshold, no surcharge
            "22.50, 1.25, 10.24",  // part-kilograms charged proportionally
    })
    void over20KgSurchargeIsAddedToBaseRate(String weightKg, String expectedSurcharge, String expectedTotal) {
        ShippingCost cost = service.calculate(new ShippingRequest(
                new BigDecimal(weightKg), DistanceZone.DOMESTIC, new BigDecimal("10.00")));

        assertThat(cost.breakdown().surcharge()).isEqualByComparingTo(expectedSurcharge);
        assertThat(cost.totalCost()).isEqualByComparingTo(expectedTotal);
    }
}
