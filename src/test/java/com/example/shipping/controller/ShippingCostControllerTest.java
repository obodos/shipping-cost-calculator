package com.example.shipping.controller;

import com.example.shipping.exception.InvalidZoneException;
import com.example.shipping.model.ShippingRequest;
import com.example.shipping.service.ShippingCostService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

@WebMvcTest(ShippingCostController.class)
@DisplayName("ShippingCostController")
class ShippingCostControllerTest {

    @Autowired
    private MockMvcTester mvc;

    @MockitoBean
    private ShippingCostService service;

    @Test
    @DisplayName("The one where an unknown zone string is rejected with 400 and an error message")
    void unknownZoneStringIsRejectedWith400AndErrorMessage() {
        MvcTestResult result = mvc.post().uri("/api/shipping/calculate")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        { "weightKg": 3.00, "zone": "LUNAR", "orderTotal": 10.00 }
                        """)
                .exchange();

        assertThat(result).hasStatus(400);
        assertThat(result).bodyJson()
                .extractingPath("$.error")
                .isEqualTo("Zone is not recognised");
    }

    @Test
    @DisplayName("The one where an invalid zone is rejected with 400 and an error message")
    void invalidZoneIsRejectedWith400AndErrorMessage() {
        given(service.calculate(any(ShippingRequest.class)))
                .willThrow(new InvalidZoneException("Zone is required"));

        MvcTestResult result = mvc.post().uri("/api/shipping/calculate")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        { "weightKg": 3.00, "zone": null, "orderTotal": 10.00 }
                        """)
                .exchange();

        assertThat(result).hasStatus(400);
        assertThat(result).bodyJson()
                .extractingPath("$.error")
                .isEqualTo("Zone is required");
    }
}
