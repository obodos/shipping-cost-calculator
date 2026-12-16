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
@DisplayName("Destination Zone Multipliers")
class DistanceZoneMultipliersAcceptanceIT {

    @Autowired
    private MockMvcTester mvc;

    @Nested
    @DisplayName("Must multiply the weight-based rate by the destination zone's multiplier to produce the zoned rate")
    class ZoneMultiplierAppliedToWeightBasedRate {

        @ParameterizedTest(name = "The one where {0}kg {1} parcel costs £{2}")
        @CsvSource({
                "3.00,  DOMESTIC,      4.99",   // ×1.0 — counter-example: Domestic never alters the rate
                "3.00,  EUROPEAN,      7.49",   // ×1.5 — £4.99 × 1.5 = £7.485 → £7.49 HALF_UP
                "3.00,  INTERNATIONAL, 12.48",  // ×2.5
                "22.00, EUROPEAN,      14.99",  // ×1.5 on surcharge-inclusive base: £8.99+£1.00=£9.99 → £14.985 → £14.99
        })
        void zoneMultiplierAppliedToWeightBasedRate(String weightKg, String zone, String expectedZonedRate) {

            MvcTestResult result = mvc.post().uri("/api/shipping/calculate")
                    .header(TestApiKeys.HEADER, TestApiKeys.USER)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                            { "weightKg": %s, "zone": "%s", "orderTotal": 10.00 }
                            """.formatted(weightKg, zone))
                    .exchange();

            assertThat(result).hasStatusOk();
            assertThat(result).bodyJson()
                    .extractingPath("$.breakdown.zonedRate")
                    .convertTo(BIG_DECIMAL)
                    .isEqualByComparingTo(expectedZonedRate);
            assertThat(result).bodyJson()
                    .extractingPath("$.totalCost")
                    .convertTo(BIG_DECIMAL)
                    .isEqualByComparingTo(expectedZonedRate);
        }
    }

    @Nested
    @DisplayName("Must reject an unknown or missing destination zone as a validation error")
    class UnknownOrMissingZoneRejected {

        @ParameterizedTest(name = "The one where {0} is rejected with a validation error")
        @CsvSource(delimiter = '|', value = {
                "unknown zone LUNAR | { \"weightKg\": 3.00, \"zone\": \"LUNAR\", \"orderTotal\": 10.00 } | Zone is not recognised",
                "a missing zone     | { \"weightKg\": 3.00, \"orderTotal\": 10.00 }                      | Zone is required",
                "a null zone        | { \"weightKg\": 3.00, \"zone\": null, \"orderTotal\": 10.00 }      | Zone is required",
        })
        void unknownOrMissingZoneIsRejectedWithValidationError(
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
    }
}
