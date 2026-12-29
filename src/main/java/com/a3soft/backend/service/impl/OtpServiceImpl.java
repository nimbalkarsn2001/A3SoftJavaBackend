package com.a3soft.backend.service.impl;

import com.a3soft.backend.entity.PasswordResetOtp;
import com.a3soft.backend.entity.User;
import com.a3soft.backend.exception.InvalidOtpException;
import com.a3soft.backend.repository.PasswordResetOtpRepository;
import com.a3soft.backend.service.EmailService;
import com.a3soft.backend.service.OtpService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;

@Service
public class OtpServiceImpl implements OtpService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final int OTP_BOUND = 1_000_000;
    private static final int RESET_TOKEN_BYTES = 32;

    private final PasswordResetOtpRepository otpRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;
    private final int otpExpirationMinutes;
    private final int maxAttempts;
    private final int resetTokenExpirationMinutes;

    public OtpServiceImpl(
            PasswordResetOtpRepository otpRepository,
            PasswordEncoder passwordEncoder,
            EmailService emailService,
            @Value("${app.otp.expiration-minutes}") int otpExpirationMinutes,
            @Value("${app.otp.max-attempts}") int maxAttempts,
            @Value("${app.otp.reset-token-expiration-minutes}") int resetTokenExpirationMinutes
    ) {
        this.otpRepository = otpRepository;
        this.passwordEncoder = passwordEncoder;
        this.emailService = emailService;
        this.otpExpirationMinutes = otpExpirationMinutes;
        this.maxAttempts = maxAttempts;
        this.resetTokenExpirationMinutes = resetTokenExpirationMinutes;
    }

    @Override
    @Transactional
    public void generateAndSendOtp(User user) {
        otpRepository.invalidateActiveOtpsForUser(user);

        String rawOtp = generateSixDigitOtp();

        PasswordResetOtp otpEntity = new PasswordResetOtp();
        otpEntity.setUser(user);
        otpEntity.setOtpHash(passwordEncoder.encode(rawOtp));
        otpEntity.setExpiresAt(Instant.now().plus(Duration.ofMinutes(otpExpirationMinutes)));
        otpEntity.setAttempts(0);
        otpEntity.setVerified(false);
        otpEntity.setUsed(false);

        otpRepository.save(otpEntity);
        emailService.sendPasswordResetOtp(user.getEmail(), rawOtp, otpExpirationMinutes);
    }

    @Override
    @Transactional(noRollbackFor = InvalidOtpException.class)
    public String verifyOtpAndIssueResetToken(User user, String rawOtp) {
        PasswordResetOtp otpEntity = otpRepository
                .findTopByUserAndUsedFalseAndVerifiedFalseOrderByCreatedAtDesc(user)
                .orElseThrow(() -> new InvalidOtpException("Invalid or expired OTP"));

        if (otpEntity.getExpiresAt().isBefore(Instant.now())) {
            otpEntity.setUsed(true);
            otpRepository.save(otpEntity);
            throw new InvalidOtpException("OTP has expired. Please request a new one.");
        }

        if (otpEntity.getAttempts() >= maxAttempts) {
            otpEntity.setUsed(true);
            otpRepository.save(otpEntity);
            throw new InvalidOtpException("Maximum OTP verification attempts exceeded. Please request a new OTP.");
        }

        if (!passwordEncoder.matches(rawOtp, otpEntity.getOtpHash())) {
            int updatedAttempts = otpEntity.getAttempts() + 1;
            otpEntity.setAttempts(updatedAttempts);
            if (updatedAttempts >= maxAttempts) {
                otpEntity.setUsed(true);
            }
            otpRepository.save(otpEntity);
            throw new InvalidOtpException("Invalid OTP");
        }

        String rawResetToken = generateResetToken();
        otpEntity.setVerified(true);
        otpEntity.setResetTokenHash(passwordEncoder.encode(rawResetToken));
        otpEntity.setExpiresAt(Instant.now().plus(Duration.ofMinutes(resetTokenExpirationMinutes)));
        otpRepository.save(otpEntity);

        return rawResetToken;
    }

    @Override
    @Transactional(noRollbackFor = InvalidOtpException.class)
    public void validateAndConsumeResetToken(User user, String rawResetToken) {
        PasswordResetOtp otpEntity = otpRepository
                .findTopByUserAndUsedFalseAndVerifiedTrueOrderByCreatedAtDesc(user)
                .orElseThrow(() -> new InvalidOtpException("Invalid or expired password reset session"));

        if (otpEntity.getExpiresAt().isBefore(Instant.now())) {
            otpEntity.setUsed(true);
            otpEntity.setResetTokenHash(null);
            otpRepository.save(otpEntity);
            throw new InvalidOtpException("Password reset session has expired. Please request a new OTP.");
        }

        if (otpEntity.getResetTokenHash() == null
                || !passwordEncoder.matches(rawResetToken, otpEntity.getResetTokenHash())) {
            throw new InvalidOtpException("Invalid password reset token");
        }

        otpEntity.setUsed(true);
        otpEntity.setResetTokenHash(null);
        otpRepository.save(otpEntity);
    }

    private String generateSixDigitOtp() {
        int code = SECURE_RANDOM.nextInt(OTP_BOUND);
        return String.format("%06d", code);
    }

    private String generateResetToken() {
        byte[] bytes = new byte[RESET_TOKEN_BYTES];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
