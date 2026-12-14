package com.example.shipping.exception;

public class InvalidWeightException extends RuntimeException {

    public InvalidWeightException(String message) {
        super(message);
    }
}
