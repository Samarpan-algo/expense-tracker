package com.samarpan.expenseservice.dto;

import java.time.Instant;

/** The single error format used by every endpoint (and by the JWT filter). */
public record ErrorResponse(Instant timestamp, int status, String error, String message) {

    public static ErrorResponse of(int status, String error, String message) {
        return new ErrorResponse(Instant.now(), status, error, message);
    }
}
