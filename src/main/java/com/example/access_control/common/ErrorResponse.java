package com.example.access_control.common;

import java.time.Instant;
import java.util.Map;

public record ErrorResponse(int status,
                            String error,
                            String message,
                            Instant timestamp,
                            Map<String, String> fieldErrors) {

    public static ErrorResponse of(int status, String error, String message) {
        return new ErrorResponse(status, error, message, Instant.now(), Map.of());
    }
}
