package com.example.shipping.acceptance;

import com.example.shipping.ShippingApplication;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.InstanceOfAssertFactories.BIG_DECIMAL;

@SpringBootTest
@AutoConfigureMockMvc
@DisplayName("API Security")
class ApiSecurityAcceptanceIT {

    @Autowired
    private MockMvcTester mvc;

    @Nested
    @DisplayName("Must reject any request without a valid API key with 401")
    class RejectRequestsWithoutValidKey {

        @ParameterizedTest(name = "The one where {2}")
        @CsvSource(nullValues = "NO_KEY", value = {
                "NO_KEY,          /api/shipping/calculate, no key is sent to the calculate endpoint",
                "not-a-real-key,  /api/shipping/calculate, an invalid key is sent to the calculate endpoint",
                "'',              /api/shipping/calculate, a blank key is sent to the calculate endpoint",
                "NO_KEY,          /api/nonexistent,        no key is sent to a path that does not exist",
        })
        void requestWithoutValidKeyGets401WithJsonErrorBody(String apiKey, String path, String description) {
            var request = mvc.post().uri(path)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                            { "weightKg": 1.0, "zone": "DOMESTIC", "orderTotal": 10.00 }
                            """);
            if (apiKey != null) {
                request = request.header("X-API-Key", apiKey);
            }
            MvcTestResult result = request.exchange();

            assertThat(result).hasStatus(401);
            assertThat(result).bodyJson().extractingPath("$.error").isEqualTo("Unauthorized");
            assertThat(result).bodyJson().extractingPath("$.message").isEqualTo("A valid API key is required");
        }
    }

    @Nested
    @DisplayName("Must grant access according to the role attached to the presented key")
    class AccessByRole {

        @Test
        @DisplayName("The one where an ADMIN key requests the rates and gets 200 with the full rate table")
        void adminKeyCanViewTheFullRateTable() {
            MvcTestResult result = mvc.get().uri("/api/admin/rates")
                    .header(TestApiKeys.HEADER, TestApiKeys.ADMIN)
                    .exchange();

            assertThat(result).hasStatusOk();
            assertRate(result, "$.weightTiers.UNDER_1KG", "2.99");
            assertRate(result, "$.weightTiers.FROM_1KG", "4.99");
            assertRate(result, "$.weightTiers.FROM_5KG", "8.99");
            assertRate(result, "$.zoneMultipliers.DOMESTIC", "1.0");
            assertRate(result, "$.zoneMultipliers.EUROPEAN", "1.5");
            assertRate(result, "$.zoneMultipliers.INTERNATIONAL", "2.5");
            assertRate(result, "$.freeShippingThreshold", "75.00");
        }

        @Test
        @DisplayName("The one where an ADMIN key requests a shipping calculation and gets 200, the same as a USER")
        void adminKeyCanAlsoCalculateShipping() {
            MvcTestResult result = mvc.post().uri("/api/shipping/calculate")
                    .header(TestApiKeys.HEADER, TestApiKeys.ADMIN)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                            { "weightKg": 3.00, "zone": "EUROPEAN", "orderTotal": 10.00 }
                            """)
                    .exchange();

            assertThat(result).hasStatusOk();
            assertRate(result, "$.totalCost", "7.49");
        }

        @Test
        @DisplayName("The one where a USER key requests a shipping calculation and gets 200")
        void userKeyCanCalculateShipping() {
            MvcTestResult result = mvc.post().uri("/api/shipping/calculate")
                    .header(TestApiKeys.HEADER, TestApiKeys.USER)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                            { "weightKg": 3.00, "zone": "EUROPEAN", "orderTotal": 10.00 }
                            """)
                    .exchange();

            assertThat(result).hasStatusOk();
            assertRate(result, "$.totalCost", "7.49");
        }

        @Test
        @DisplayName("The one where a USER key requests the admin rates and gets 403 forbidden")
        void userKeyIsForbiddenFromAdminRates() {
            MvcTestResult result = mvc.get().uri("/api/admin/rates")
                    .header(TestApiKeys.HEADER, TestApiKeys.USER)
                    .exchange();

            assertThat(result).hasStatus(403);
            assertThat(result).bodyJson().extractingPath("$.error").isEqualTo("Forbidden");
            assertThat(result).bodyJson().extractingPath("$.message")
                    .isEqualTo("This API key does not have access to this resource");
        }
    }

    @Nested
    @DisplayName("Should keep API documentation public without a key")
    class PublicDocumentation {

        @ParameterizedTest(name = "The one where {2} with no key gets {1}")
        @CsvSource({
                "/swagger-ui.html,        302, the Swagger UI entry page is requested",
                "/swagger-ui/index.html,  200, the Swagger UI page is requested",
                "/v3/api-docs,            200, the OpenAPI JSON is requested",
        })
        void documentationNeedsNoKey(String path, int expectedStatus, String description) {
            MvcTestResult result = mvc.get().uri(path).exchange();

            assertThat(result).hasStatus(expectedStatus);
        }
    }

    @Nested
    @DisplayName("Must take the USER and ADMIN keys from configuration")
    @TestPropertySource(properties = {
            "API_USER_KEY=configured-user-key",
            "API_ADMIN_KEY=configured-admin-key"})
    class KeysFromConfiguration {

        @Test
        @DisplayName("The one where the key configured for USER authenticates as USER")
        void configuredUserKeyAuthenticatesAsUser() {
            MvcTestResult calculate = calculateWithKey("configured-user-key");
            MvcTestResult adminRates = mvc.get().uri("/api/admin/rates")
                    .header(TestApiKeys.HEADER, "configured-user-key")
                    .exchange();

            assertThat(calculate).hasStatusOk();
            assertThat(adminRates).hasStatus(403);
        }

        @Test
        @DisplayName("The one where the key configured for ADMIN authenticates as ADMIN")
        void configuredAdminKeyAuthenticatesAsAdmin() {
            MvcTestResult adminRates = mvc.get().uri("/api/admin/rates")
                    .header(TestApiKeys.HEADER, "configured-admin-key")
                    .exchange();

            assertThat(adminRates).hasStatusOk();
        }

        @Test
        @DisplayName("The one where a key that is no longer in configuration gets 401")
        void keyRemovedFromConfigurationIsRejected() {
            assertThat(calculateWithKey(TestApiKeys.USER)).hasStatus(401);
            assertThat(calculateWithKey(TestApiKeys.ADMIN)).hasStatus(401);
        }

        private MvcTestResult calculateWithKey(String apiKey) {
            return mvc.post().uri("/api/shipping/calculate")
                    .header(TestApiKeys.HEADER, apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                            { "weightKg": 3.00, "zone": "DOMESTIC", "orderTotal": 10.00 }
                            """)
                    .exchange();
        }
    }

    @Nested
    @DisplayName("Must accept no key when none is supplied")
    @TestPropertySource(properties = {"API_USER_KEY=", "API_ADMIN_KEY="})
    class NoKeysSupplied {

        @ParameterizedTest(name = "The one where the key sent is [{0}] and gets 401")
        @ValueSource(strings = {"", "test-user-key", "dev-user-key", "dev-admin-key"})
        void everyKeyIsRejected(String apiKey) {
            MvcTestResult result = mvc.get().uri("/api/admin/rates")
                    .header(TestApiKeys.HEADER, apiKey)
                    .exchange();

            assertThat(result).hasStatus(401);
        }
    }

    @Nested
    @DisplayName("Must refuse to start when both roles share a key")
    class RefuseToStartWithSharedKey {

        @Test
        @DisplayName("The one where USER and ADMIN have the same key, so the application does not start")
        void applicationDoesNotStart() {
            SpringApplication application = new SpringApplication(ShippingApplication.class);

            assertThatThrownBy(() -> application.run(
                    "--server.port=0", "--API_USER_KEY=same-key", "--API_ADMIN_KEY=same-key")
                    .close())
                    .hasRootCauseMessage("api.keys entries must not share a key");
        }
    }

    private static void assertRate(MvcTestResult result, String path, String expected) {
        assertThat(result).bodyJson()
                .extractingPath(path)
                .convertTo(BIG_DECIMAL)
                .isEqualByComparingTo(expected);
    }
}
