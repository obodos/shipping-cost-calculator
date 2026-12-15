package com.example.shipping.controller;

import com.example.shipping.exception.InvalidOrderTotalException;
import com.example.shipping.exception.InvalidWeightException;
import com.example.shipping.exception.InvalidZoneException;
import com.example.shipping.model.DistanceZone;
import com.example.shipping.model.ErrorResponse;
import com.example.shipping.model.ShippingCost;
import com.example.shipping.model.ShippingRequest;
import com.example.shipping.service.ShippingCostService;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.exc.MismatchedInputException;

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

    @ExceptionHandler(InvalidOrderTotalException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResponse rejectInvalidOrderTotal(InvalidOrderTotalException e) {
        return new ErrorResponse(e.getMessage());
    }

    @ExceptionHandler(InvalidWeightException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResponse rejectInvalidWeight(InvalidWeightException e) {
        return new ErrorResponse(e.getMessage());
    }

    @ExceptionHandler(InvalidZoneException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResponse rejectInvalidZone(InvalidZoneException e) {
        return new ErrorResponse(e.getMessage());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResponse rejectUnrecognisedZone(HttpMessageNotReadableException e) {
        if (e.getCause() instanceof MismatchedInputException mie
                && mie.getTargetType() == DistanceZone.class) {
            return new ErrorResponse("Zone is not recognised");
        }
        return new ErrorResponse("Invalid request body");
    }
}
