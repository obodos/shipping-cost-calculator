package com.example.shipping.exception;

import com.example.shipping.model.DistanceZone;
import com.example.shipping.model.ErrorResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import tools.jackson.databind.exc.MismatchedInputException;

/** Maps domain exceptions and unreadable request bodies to 400 responses for every controller. */
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler({
            InvalidOrderTotalException.class,
            InvalidWeightException.class,
            InvalidZoneException.class})
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResponse rejectInvalidInput(RuntimeException e) {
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
