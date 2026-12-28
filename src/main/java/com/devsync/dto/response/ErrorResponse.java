package com.devsync.dto.response;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.Instant;

/**
 * Standard error envelope returned by GlobalExceptionHandler for all 4xx / 5xx
 * responses.
 */
@Data
@AllArgsConstructor
public class ErrorResponse {
    private String code;
    private String message;
    private Instant timestamp;

    public ErrorResponse(String code, String message) {
        this(code, message, Instant.now());
    }
}
