package com.a3soft.backend.service;

import com.a3soft.backend.entity.PasswordResetOtp;
import com.a3soft.backend.entity.User;
import com.a3soft.backend.exception.InvalidOtpException;
import com.a3soft.backend.repository.PasswordResetOtpRepository;
import com.a3soft.backend.service.impl.OtpServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OtpServiceImplTest {

    @Mock
    private PasswordResetOtpRepository otpRepository;

    @Mock
    private EmailService emailService;

    private PasswordEncoder passwordEncoder;
    private OtpServiceImpl otpService;
    private User user;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder();
        otpService = new OtpServiceImpl(otpRepository, passwordEncoder, emailService, 10, 3, 10);
        user = new User();
        user.setId(1L);
        user.setEmail("john@example.com");
    }

    @Test
    void generateAndSendOtpStoresBcryptHashOnly() {
        otpService.generateAndSendOtp(user);

        verify(otpRepository).invalidateActiveOtpsForUser(user);

        ArgumentCaptor<PasswordResetOtp> entityCaptor = ArgumentCaptor.forClass(PasswordResetOtp.class);
        verify(otpRepository).save(entityCaptor.capture());

        ArgumentCaptor<String> otpCaptor = ArgumentCaptor.forClass(String.class);
        verify(emailService).sendPasswordResetOtp(eq("john@example.com"), otpCaptor.capture(), eq(10));

        String sentOtp = otpCaptor.getValue();
        PasswordResetOtp saved = entityCaptor.getValue();

        assertTrue(sentOtp.matches("\\d{6}"));
        assertNotEquals(sentOtp, saved.getOtpHash());
        assertTrue(passwordEncoder.matches(sentOtp, saved.getOtpHash()));
    }

    @Test
    void verifyValidOtpMarksVerifiedAndReturnsResetToken() {
        PasswordResetOtp otp = new PasswordResetOtp();
        otp.setUser(user);
        otp.setOtpHash(passwordEncoder.encode("123456"));
        otp.setExpiresAt(Instant.now().plus(Duration.ofMinutes(5)));

        when(otpRepository.findTopByUserAndUsedFalseAndVerifiedFalseOrderByCreatedAtDesc(user))
                .thenReturn(Optional.of(otp));

        String resetToken = otpService.verifyOtpAndIssueResetToken(user, "123456");

        assertNotNull(resetToken);
        assertTrue(otp.isVerified());
        assertFalse(otp.isUsed());
        assertTrue(passwordEncoder.matches(resetToken, otp.getResetTokenHash()));
        verify(otpRepository).save(otp);
    }

    @Test
    void verifyInvalidOtpIncrementsAttemptsAndInvalidatesAtMax() {
        PasswordResetOtp otp = new PasswordResetOtp();
        otp.setUser(user);
        otp.setOtpHash(passwordEncoder.encode("123456"));
        otp.setExpiresAt(Instant.now().plus(Duration.ofMinutes(5)));
        otp.setAttempts(2);

        when(otpRepository.findTopByUserAndUsedFalseAndVerifiedFalseOrderByCreatedAtDesc(user))
                .thenReturn(Optional.of(otp));

        assertThrows(InvalidOtpException.class, () -> otpService.verifyOtpAndIssueResetToken(user, "000000"));
        assertEquals(3, otp.getAttempts());
        assertTrue(otp.isUsed());
        verify(otpRepository).save(otp);
    }

    @Test
    void verifyExpiredOtpThrowsAndMarksUsed() {
        PasswordResetOtp otp = new PasswordResetOtp();
        otp.setUser(user);
        otp.setOtpHash(passwordEncoder.encode("123456"));
        otp.setExpiresAt(Instant.now().minus(Duration.ofMinutes(1)));

        when(otpRepository.findTopByUserAndUsedFalseAndVerifiedFalseOrderByCreatedAtDesc(user))
                .thenReturn(Optional.of(otp));

        assertThrows(InvalidOtpException.class, () -> otpService.verifyOtpAndIssueResetToken(user, "123456"));
        assertTrue(otp.isUsed());
        verify(otpRepository).save(otp);
    }

    @Test
    void validateAndConsumeResetTokenMarksUsedAndClearsHash() {
        PasswordResetOtp otp = new PasswordResetOtp();
        otp.setUser(user);
        otp.setVerified(true);
        otp.setResetTokenHash(passwordEncoder.encode("valid-reset-token"));
        otp.setExpiresAt(Instant.now().plus(Duration.ofMinutes(5)));

        when(otpRepository.findTopByUserAndUsedFalseAndVerifiedTrueOrderByCreatedAtDesc(user))
                .thenReturn(Optional.of(otp));

        otpService.validateAndConsumeResetToken(user, "valid-reset-token");

        assertTrue(otp.isUsed());
        assertNull(otp.getResetTokenHash());
        verify(otpRepository).save(any(PasswordResetOtp.class));
    }
}
