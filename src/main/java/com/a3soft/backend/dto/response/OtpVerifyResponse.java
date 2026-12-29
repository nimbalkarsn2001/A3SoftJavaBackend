package com.a3soft.backend.dto.response;

public record OtpVerifyResponse(
        boolean success,
        String message,
        String resetToken
) {
}
