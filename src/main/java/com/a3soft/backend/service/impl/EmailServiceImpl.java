package com.a3soft.backend.service.impl;

import com.a3soft.backend.service.EmailService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailServiceImpl implements EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailServiceImpl.class);

    private final JavaMailSender mailSender;
    private final String fromAddress;

    public EmailServiceImpl(
            JavaMailSender mailSender,
            @Value("${app.mail.from}") String fromAddress
    ) {
        this.mailSender = mailSender;
        this.fromAddress = fromAddress;
    }

    @Override
    public void sendPasswordResetOtp(String recipientEmail, String otp, int expirationMinutes) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromAddress);
        message.setTo(recipientEmail);
        message.setSubject("A3SoftSolutions - Password Reset OTP");
        message.setText(
                "Hello,\n\n"
                        + "Your one-time password (OTP) to reset your A3SoftSolutions account password is:\n\n"
                        + otp + "\n\n"
                        + "This code expires in " + expirationMinutes + " minutes.\n"
                        + "If you did not request a password reset, please ignore this email.\n"
        );
        mailSender.send(message);
        // Intentionally never log the OTP value or sensitive contents.
        log.info("Password reset OTP email dispatched");
    }
}
