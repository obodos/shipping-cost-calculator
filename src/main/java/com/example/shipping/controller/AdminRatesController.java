package com.example.shipping.controller;

import com.example.shipping.model.RateTable;
import com.example.shipping.service.ShippingCostService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
public class AdminRatesController {

    private final ShippingCostService service;

    public AdminRatesController(ShippingCostService service) {
        this.service = service;
    }

    @GetMapping("/rates")
    public RateTable rates() {
        return service.rateTable();
    }
}
