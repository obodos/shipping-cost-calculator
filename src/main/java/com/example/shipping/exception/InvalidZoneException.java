package com.example.shipping.exception;

public class InvalidZoneException extends RuntimeException {

    public InvalidZoneException(String message) {
        super(message);
    }
}
