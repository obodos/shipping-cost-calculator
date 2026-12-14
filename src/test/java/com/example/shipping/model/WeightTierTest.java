package com.example.shipping.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("WeightTier classification")
class WeightTierTest {

    @ParameterizedTest(name = "The one where {0}kg has base rate £{1}")
    @CsvSource({
            "0.50, 2.99",
            "1.00, 4.99",
            "5.00, 8.99",
    })
    void weightTierBaseRate(String weightKg, String expectedBaseRate) {
        assertThat(WeightTier.forWeight(new BigDecimal(weightKg)).baseRate())
                .isEqualByComparingTo(expectedBaseRate);
    }
}
