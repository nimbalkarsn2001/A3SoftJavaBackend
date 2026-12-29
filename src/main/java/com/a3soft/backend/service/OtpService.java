package com.a3soft.backend.service;

import com.a3soft.backend.entity.User;

public interface OtpService {

    void generateAndSendOtp(User user);

    String verifyOtpAndIssueResetToken(User user, String rawOtp);

    void validateAndConsumeResetToken(User user, String rawResetToken);
}
