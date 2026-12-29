package com.a3soft.backend.dto.response;

public record ApiResponse(
        boolean success,
        String message,
        String email
) {
    public static ApiResponse ok(String message) {
        return new ApiResponse(true, message, null);
    }

    public static ApiResponse ok(String message, String email) {
        return new ApiResponse(true, message, email);
    }
}
