package com.a3soft.backend.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorResponse(
        boolean success,
        String error,
        int status,
        Instant timestamp,
        Map<String, String> fieldErrors
) {
    public static ErrorResponse of(String error, int status) {
        return new ErrorResponse(false, error, status, Instant.now(), null);
    }

    public static ErrorResponse validation(String error, int status, Map<String, String> fieldErrors) {
        return new ErrorResponse(false, error, status, Instant.now(), fieldErrors);
    }
}
