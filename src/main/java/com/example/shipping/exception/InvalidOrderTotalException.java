package com.example.shipping.exception;

public class InvalidOrderTotalException extends RuntimeException {

    public InvalidOrderTotalException(String message) {
        super(message);
    }
}
