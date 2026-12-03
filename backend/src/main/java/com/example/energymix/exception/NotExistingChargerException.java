package com.example.energymix.exception;

public class NotExistingChargerException extends RuntimeException {
    public NotExistingChargerException(String message) {
        super(message);
    }
}
