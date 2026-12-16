package com.example.shipping.acceptance;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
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
@DisplayName("Free Shipping for Qualifying Domestic and European Orders")
class FreeShippingAcceptanceIT {

    @Autowired
    private MockMvcTester mvc;

    @Nested
    @DisplayName("Must charge £0.00 shipping when a domestic or European order's total is £50.00 or more")
    class QualifyingOrderGetsFreeShipping {

        // Headline example only — the £50.00 / £49.99 boundaries are enumerated at the service tier.
        @ParameterizedTest(name = "The one where a {0} 3kg order of £80.00 costs £0.00")
        @CsvSource({"DOMESTIC", "EUROPEAN"})
        void domesticOrEuropeanOrderAboveThresholdGetsFreeShipping(String zone) {

            MvcTestResult result = mvc.post().uri("/api/shipping/calculate")
                    .header(TestApiKeys.HEADER, TestApiKeys.USER)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                            { "weightKg": 3.00, "zone": "%s", "orderTotal": 80.00 }
                            """.formatted(zone))
                    .exchange();

            assertThat(result).hasStatusOk();
            assertThat(result).bodyJson()
                    .extractingPath("$.totalCost")
                    .convertTo(BIG_DECIMAL)
                    .isEqualByComparingTo("0.00");
            assertThat(result).bodyJson()
                    .extractingPath("$.breakdown.freeShippingApplied")
                    .isEqualTo(true);
        }
    }

    @Nested
    @DisplayName("Must never give free shipping to international orders")
    class InternationalOrdersNeverGetFreeShipping {

        @Test
        @DisplayName("The one where a 3kg international order of £200.00 costs £12.48 with no free shipping")
        void internationalOrdersNeverGetFreeShipping() {

            MvcTestResult result = mvc.post().uri("/api/shipping/calculate")
                    .header(TestApiKeys.HEADER, TestApiKeys.USER)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                            { "weightKg": 3.00, "zone": "INTERNATIONAL", "orderTotal": 200.00 }
                            """)
                    .exchange();

            assertThat(result).hasStatusOk();
            assertThat(result).bodyJson()
                    .extractingPath("$.totalCost")
                    .convertTo(BIG_DECIMAL)
                    .isEqualByComparingTo("12.48");
            assertThat(result).bodyJson()
                    .extractingPath("$.breakdown.freeShippingApplied")
                    .isEqualTo(false);
        }
    }

    @Nested
    @DisplayName("Must show the free-shipping decision in the response breakdown")
    class FreeShippingDecisionShownInBreakdown {

        @Test
        @DisplayName("The one where a qualifying £80.00 domestic order shows freeShippingApplied: true and still exposes the baseRate and zonedRate that would have applied")
        void qualifyingOrderShowsFreeShippingAppliedAndPreservesBreakdownRates() {

            MvcTestResult result = mvc.post().uri("/api/shipping/calculate")
                    .header(TestApiKeys.HEADER, TestApiKeys.USER)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                            { "weightKg": 3.00, "zone": "DOMESTIC", "orderTotal": 80.00 }
                            """)
                    .exchange();

            assertThat(result).hasStatusOk();
            assertThat(result).bodyJson()
                    .extractingPath("$.totalCost")
                    .convertTo(BIG_DECIMAL)
                    .isEqualByComparingTo("0.00");
            assertThat(result).bodyJson()
                    .extractingPath("$.breakdown.freeShippingApplied")
                    .isEqualTo(true);
            assertThat(result).bodyJson()
                    .extractingPath("$.breakdown.baseRate")
                    .convertTo(BIG_DECIMAL)
                    .isEqualByComparingTo("4.99");
            assertThat(result).bodyJson()
                    .extractingPath("$.breakdown.zonedRate")
                    .convertTo(BIG_DECIMAL)
                    .isEqualByComparingTo("4.99");
        }

        @Test
        @DisplayName("The one where a £40.00 domestic order returns freeShippingApplied: false and totalCost equal to the zoned rate (counter-example)")
        void nonQualifyingOrderShowsFreeShippingAppliedFalse() {

            MvcTestResult result = mvc.post().uri("/api/shipping/calculate")
                    .header(TestApiKeys.HEADER, TestApiKeys.USER)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                            { "weightKg": 3.00, "zone": "DOMESTIC", "orderTotal": 40.00 }
                            """)
                    .exchange();

            assertThat(result).hasStatusOk();
            assertThat(result).bodyJson()
                    .extractingPath("$.breakdown.freeShippingApplied")
                    .isEqualTo(false);
            assertThat(result).bodyJson()
                    .extractingPath("$.totalCost")
                    .convertTo(BIG_DECIMAL)
                    .isEqualByComparingTo("4.99");
        }
    }

    @Nested
    @DisplayName("Must reject a missing or negative orderTotal as a validation error")
    class MissingOrNegativeOrderTotalRejected {

        @ParameterizedTest(name = "The one where {0} is rejected with \"{2}\"")
        @CsvSource(delimiter = '|', value = {
                "a negative order total  | { \"weightKg\": 3.00, \"zone\": \"DOMESTIC\", \"orderTotal\": -1.00 } | Order total must not be negative",
                "a null order total      | { \"weightKg\": 3.00, \"zone\": \"DOMESTIC\", \"orderTotal\": null }  | Order total is required",
                "a missing order total   | { \"weightKg\": 3.00, \"zone\": \"DOMESTIC\" }                        | Order total is required",
        })
        void invalidOrderTotalIsRejectedWith400(
                String description, String requestBody, String expectedError) {

            MvcTestResult result = mvc.post().uri("/api/shipping/calculate")
                    .header(TestApiKeys.HEADER, TestApiKeys.USER)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(requestBody)
                    .exchange();

            assertThat(result).hasStatus(400);
            assertThat(result).bodyJson()
                    .extractingPath("$.error")
                    .isEqualTo(expectedError);
        }

        @Test
        @DisplayName("The one where £0.00 is accepted and doesn't qualify for free shipping (counter-example)")
        void zeroOrderTotalIsAcceptedAndDoesNotQualify() {

            MvcTestResult result = mvc.post().uri("/api/shipping/calculate")
                    .header(TestApiKeys.HEADER, TestApiKeys.USER)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                            { "weightKg": 3.00, "zone": "DOMESTIC", "orderTotal": 0.00 }
                            """)
                    .exchange();

            assertThat(result).hasStatusOk();
            assertThat(result).bodyJson()
                    .extractingPath("$.totalCost")
                    .convertTo(BIG_DECIMAL)
                    .isEqualByComparingTo("4.99");
            assertThat(result).bodyJson()
                    .extractingPath("$.breakdown.freeShippingApplied")
                    .isEqualTo(false);
        }
    }
}
