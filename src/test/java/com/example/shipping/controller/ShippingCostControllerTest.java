package com.example.shipping.controller;

import com.example.shipping.exception.InvalidWeightException;
import com.example.shipping.model.DistanceZone;
import com.example.shipping.model.ShippingCost;
import com.example.shipping.model.ShippingRequest;
import com.example.shipping.service.ShippingCostService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.InstanceOfAssertFactories.BIG_DECIMAL;
import static org.mockito.BDDMockito.given;

@WebMvcTest(ShippingCostController.class)
class ShippingCostControllerTest {

    @Autowired
    private MockMvcTester mvc;

    @MockitoBean
    private ShippingCostService service;

    @Test
    @DisplayName("The one where the endpoint returns the base rate in the breakdown")
    void returnsBaseRateInBreakdown() {
        given(service.calculate(new ShippingRequest(
                new BigDecimal("0.50"), DistanceZone.DOMESTIC, new BigDecimal("10.00"))))
                .willReturn(new ShippingCost(
                        new BigDecimal("2.99"),
                        new ShippingCost.Breakdown(new BigDecimal("2.99"), BigDecimal.ZERO)));

        assertThat(mvc.post().uri("/api/shipping/calculate")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        { "weightKg": 0.50, "zone": "DOMESTIC", "orderTotal": 10.00 }
                        """))
                .hasStatusOk()
                .bodyJson()
                .extractingPath("$.breakdown.baseRate")
                .convertTo(BIG_DECIMAL)
                .isEqualByComparingTo("2.99");
    }

    @Test
    @DisplayName("The one where a rejected weight is returned as a 400 validation error")
    void rejectedWeightIsReturnedAsBadRequest() {
        given(service.calculate(new ShippingRequest(
                new BigDecimal("0.00"), DistanceZone.DOMESTIC, new BigDecimal("10.00"))))
                .willThrow(new InvalidWeightException("Weight must be greater than 0kg"));

        assertThat(mvc.post().uri("/api/shipping/calculate")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        { "weightKg": 0.00, "zone": "DOMESTIC", "orderTotal": 10.00 }
                        """))
                .hasStatus(400);
    }
}
