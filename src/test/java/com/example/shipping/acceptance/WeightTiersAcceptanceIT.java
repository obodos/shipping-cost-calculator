package com.example.shipping.acceptance;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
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
                "3.00,  4.99",   // 1–5kg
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
    @DisplayName("Must add £0.50 for every kg over 20kg on top of the £8.99 base, charged on the exact overage")
    class Over20KgSurcharge {

        @ParameterizedTest(name = "The one where {0}kg has base £{1}, surcharge £{2}, totalling £{3}")
        @CsvSource({
                "22.50, 8.99, 1.25, 10.24",   // 2.5kg over: 2.5 × £0.50 = £1.25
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

        @ParameterizedTest(name = "The one where {0}kg is accepted and costs £{1}")
        @CsvSource({
                "50.00, 23.99",  // boundary: max accepted (£8.99 + 30 × £0.50)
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

        @ParameterizedTest(name = "The one where {0} is rejected with the message \"{2}\"")
        @CsvSource(delimiter = '|', value = {
                "weight of 0.00kg         | { \"weightKg\": 0.00, \"zone\": \"DOMESTIC\", \"orderTotal\": 10.00 }  | Weight must be greater than 0kg",
                "weight of 50.01kg        | { \"weightKg\": 50.01, \"zone\": \"DOMESTIC\", \"orderTotal\": 10.00 } | Weight must be no more than 50kg",
                "a missing weight         | { \"zone\": \"DOMESTIC\", \"orderTotal\": 10.00 }                         | Weight is required",
        })
        void invalidWeightsAreRejectedWithReason(String description, String requestBody, String expectedMessage) {
            MvcTestResult result = mvc.post().uri("/api/shipping/calculate")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(requestBody)
                    .exchange();

            assertThat(result).hasStatus(400);
            assertThat(result).bodyJson().extractingPath("$.error").isEqualTo(expectedMessage);
        }
    }
}
