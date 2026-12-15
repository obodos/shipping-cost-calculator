package com.example.shipping.acceptance;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.InstanceOfAssertFactories.BIG_DECIMAL;

@SpringBootTest
@AutoConfigureMockMvc
@DisplayName("Weight-Based Tiered Shipping")
class WeightTiersAcceptanceIT {

    @Autowired
    private MockMvcTester mvc;

    @Nested
    @DisplayName("Must set the base shipping rate from the parcel's weight tier, with tier boundaries lower-bound inclusive")
    class WeightTierBaseRate {

        @ParameterizedTest(name = "The one where {0}kg weighs in at the base rate of £{1}")
        @CsvSource({
                "0.50,  2.99",   // under 1kg
                "1.00,  4.99",   // boundary: 1kg lands in 1–5kg tier
                "3.00,  4.99",   // 1–5kg
                "5.00,  8.99",   // boundary: 5kg lands in 5–20kg tier
                "12.00, 8.99",   // 5–20kg
                "20.00, 8.99",   // boundary: 20kg lands in over-20kg tier, 0kg of surcharge
        })
        void baseRateIsSetByWeightTier(String weightKg, String expectedBaseRate) {
            MvcTestResult result = mvc.post().uri("/api/shipping/calculate")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                            { "weightKg": %s, "zone": "DOMESTIC", "orderTotal": 10.00 }
                            """.formatted(weightKg))
                    .exchange();

            assertThat(result).hasStatusOk();
            assertThat(result).bodyJson()
                    .extractingPath("$.breakdown.baseRate")
                    .convertTo(BIG_DECIMAL)
                    .isEqualByComparingTo(expectedBaseRate);
        }
    }

    @Nested
    @DisplayName("Must add \u00a30.50 for every kg over 20kg on top of the \u00a38.99 base, charged on the exact overage")
    class Over20KgSurcharge {

        @ParameterizedTest(name = "The one where {0}kg has base \u00a3{1}, surcharge \u00a3{2}, totalling \u00a3{3}")
        @CsvSource({
                "22.00, 8.99, 1.00,  9.99",   // 2kg over: 2 \u00d7 \u00a30.50 = \u00a31.00
                "22.50, 8.99, 1.25, 10.24",   // 2.5kg over: 2.5 \u00d7 \u00a30.50 = \u00a31.25
                "20.00, 8.99, 0.00,  8.99",   // counter-example: exactly at threshold, no surcharge
        })
        void over20KgSurchargeIsAddedToBaseRate(
                String weightKg, String expectedBase, String expectedSurcharge, String expectedTotal) {

            MvcTestResult result = mvc.post().uri("/api/shipping/calculate")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                            { "weightKg": %s, "zone": "DOMESTIC", "orderTotal": 10.00 }
                            """.formatted(weightKg))
                    .exchange();

            assertThat(result).hasStatusOk();
            assertThat(result).bodyJson()
                    .extractingPath("$.breakdown.baseRate")
                    .convertTo(BIG_DECIMAL)
                    .isEqualByComparingTo(expectedBase);
            assertThat(result).bodyJson()
                    .extractingPath("$.breakdown.surcharge")
                    .convertTo(BIG_DECIMAL)
                    .isEqualByComparingTo(expectedSurcharge);
            assertThat(result).bodyJson()
                    .extractingPath("$.totalCost")
                    .convertTo(BIG_DECIMAL)
                    .isEqualByComparingTo(expectedTotal);
        }
    }

    @Nested
    @DisplayName("Must accept only weights greater than 0kg and no more than 50kg")
    class WeightBounds {

        @ParameterizedTest(name = "The one where {0}kg is accepted and costs \u00a3{1}")
        @CsvSource({
                "0.01, 2.99",    // smallest positive weight is valid
                "50.00, 23.99",  // boundary: max accepted (\u00a38.99 + 30 \u00d7 \u00a30.50)
        })
        void validBoundaryWeightsAreAccepted(String weightKg, String expectedTotal) {
            MvcTestResult result = mvc.post().uri("/api/shipping/calculate")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                            { "weightKg": %s, "zone": "DOMESTIC", "orderTotal": 10.00 }
                            """.formatted(weightKg))
                    .exchange();

            assertThat(result).hasStatusOk();
            assertThat(result).bodyJson()
                    .extractingPath("$.totalCost")
                    .convertTo(BIG_DECIMAL)
                    .isEqualByComparingTo(expectedTotal);
        }

        @ParameterizedTest(name = "The one where {0}kg is rejected as a validation error")
        @CsvSource({
                "0.00",    // zero weight not allowed
                "-3.00",   // negative weight not allowed
                "50.01",   // above the 50kg maximum
        })
        void outOfBoundsWeightsAreRejected(String weightKg) {
            MvcTestResult result = mvc.post().uri("/api/shipping/calculate")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                            { "weightKg": %s, "zone": "DOMESTIC", "orderTotal": 10.00 }
                            """.formatted(weightKg))
                    .exchange();

            assertThat(result).hasStatus(400);
        }

        @ParameterizedTest(name = "The one where the weight is missing from {0} and is rejected as a validation error")
        @ValueSource(strings = {
                "{ \"zone\": \"DOMESTIC\", \"orderTotal\": 10.00 }",
                "{ \"weightKg\": null, \"zone\": \"DOMESTIC\", \"orderTotal\": 10.00 }",
        })
        void missingWeightIsRejected(String requestBody) {
            MvcTestResult result = mvc.post().uri("/api/shipping/calculate")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(requestBody)
                    .exchange();

            assertThat(result).hasStatus(400);
        }
    }
}
