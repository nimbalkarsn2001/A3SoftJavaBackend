package com.a3soft.backend.dto.response;

public record AuthResponse(
        boolean success,
        String token,
        String tokenType,
        long expiresIn,
        String email,
        String firstName,
        String lastName,
        String role
) {
}
