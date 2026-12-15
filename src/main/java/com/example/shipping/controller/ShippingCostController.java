package com.example.shipping.controller;

import com.example.shipping.exception.InvalidWeightException;
import com.example.shipping.model.ErrorResponse;
import com.example.shipping.model.ShippingCost;
import com.example.shipping.model.ShippingRequest;
import com.example.shipping.service.ShippingCostService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/shipping")
public class ShippingCostController {

    private final ShippingCostService service;

    public ShippingCostController(ShippingCostService service) {
        this.service = service;
    }

    @PostMapping("/calculate")
    public ShippingCost calculate(@RequestBody ShippingRequest request) {
        return service.calculate(request);
    }

    @ExceptionHandler(InvalidWeightException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResponse rejectInvalidRequest(InvalidWeightException e) {
        return new ErrorResponse(e.getMessage());
    }
}
