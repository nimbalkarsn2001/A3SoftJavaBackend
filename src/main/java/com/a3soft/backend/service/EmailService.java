package com.a3soft.backend.service;

public interface EmailService {

    void sendPasswordResetOtp(String recipientEmail, String otp, int expirationMinutes);
}
