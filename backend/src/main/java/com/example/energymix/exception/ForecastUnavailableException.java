package com.example.energymix.exception;

public class ForecastUnavailableException extends RuntimeException {
    public ForecastUnavailableException(String message) {
        super(message);
    }
}
