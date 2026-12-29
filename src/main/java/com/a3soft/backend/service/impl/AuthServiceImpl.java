package com.a3soft.backend.service.impl;

import com.a3soft.backend.dto.request.ForgotPasswordRequest;
import com.a3soft.backend.dto.request.LoginRequest;
import com.a3soft.backend.dto.request.ResetPasswordRequest;
import com.a3soft.backend.dto.request.SignupRequest;
import com.a3soft.backend.dto.request.VerifyOtpRequest;
import com.a3soft.backend.dto.response.ApiResponse;
import com.a3soft.backend.dto.response.AuthResponse;
import com.a3soft.backend.dto.response.OtpVerifyResponse;
import com.a3soft.backend.entity.User;
import com.a3soft.backend.exception.BadRequestException;
import com.a3soft.backend.exception.DuplicateResourceException;
import com.a3soft.backend.exception.InvalidOtpException;
import com.a3soft.backend.repository.UserRepository;
import com.a3soft.backend.security.JwtService;
import com.a3soft.backend.service.AuthService;
import com.a3soft.backend.service.OtpService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class AuthServiceImpl implements AuthService {

    private static final String FORGOT_PASSWORD_RESPONSE =
            "If an account exists for this email, an OTP has been sent.";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final OtpService otpService;

    public AuthServiceImpl(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            JwtService jwtService,
            OtpService otpService
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.otpService = otpService;
    }

    @Override
    @Transactional
    public ApiResponse signup(SignupRequest request) {
        if (!request.getPassword().equals(request.getConfirmpassword())) {
            throw new BadRequestException("Password and confirm password do not match");
        }

        String normalizedEmail = normalizeEmail(request.getEmail());
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new DuplicateResourceException("An account with this email already exists");
        }

        User user = new User();
        user.setFirstName(request.getFirstName().trim());
        user.setLastName(request.getLastName().trim());
        user.setMobileNumber(trimToNull(request.getMobileNumber()));
        user.setEmail(normalizedEmail);
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setAddressLineOne(trimToNull(request.getAddressLineOne()));
        user.setAddressLineTwo(trimToNull(request.getAddressLineTwo()));
        user.setCity(trimToNull(request.getCity()));
        user.setState(trimToNull(request.getState()));
        user.setCountry(trimToNull(request.getCountry()));
        user.setPostalCode(trimToNull(request.getPostalCode()));
        user.setRole("ROLE_USER");
        user.setEnabled(true);

        User saved = userRepository.save(user);
        return ApiResponse.ok("User registered successfully", saved.getEmail());
    }

    @Override
    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = normalizeEmail(request.getEmail());

        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(normalizedEmail, request.getPassword())
        );

        UserDetails userDetails = (UserDetails) authentication.getPrincipal();
        User user = userRepository.findByEmailIgnoreCase(userDetails.getUsername())
                .orElseThrow(() -> new BadRequestException("Unable to load authenticated user"));

        String token = jwtService.generateToken(userDetails, user.getRole());

        return new AuthResponse(
                true,
                token,
                "Bearer",
                jwtService.getExpirationSeconds(),
                user.getEmail(),
                user.getFirstName(),
                user.getLastName(),
                user.getRole()
        );
    }

    @Override
    @Transactional
    public ApiResponse forgotPassword(ForgotPasswordRequest request) {
        String normalizedEmail = normalizeEmail(request.getEmail());
        userRepository.findByEmailIgnoreCase(normalizedEmail)
                .filter(User::isEnabled)
                .ifPresent(otpService::generateAndSendOtp);

        return ApiResponse.ok(FORGOT_PASSWORD_RESPONSE);
    }

    @Override
    @Transactional(noRollbackFor = InvalidOtpException.class)
    public OtpVerifyResponse verifyOtp(VerifyOtpRequest request) {
        String normalizedEmail = normalizeEmail(request.getEmail());
        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .filter(User::isEnabled)
                .orElseThrow(() -> new InvalidOtpException("Invalid or expired OTP"));

        String resetToken = otpService.verifyOtpAndIssueResetToken(user, request.getOtp());
        return new OtpVerifyResponse(true, "OTP verified successfully", resetToken);
    }

    @Override
    @Transactional(noRollbackFor = InvalidOtpException.class)
    public ApiResponse resetPassword(ResetPasswordRequest request) {
        if (!request.getNewPassword().equals(request.getConfirmPassword())) {
            throw new BadRequestException("New password and confirm password do not match");
        }

        String normalizedEmail = normalizeEmail(request.getEmail());
        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .filter(User::isEnabled)
                .orElseThrow(() -> new InvalidOtpException("Invalid or expired password reset session"));

        otpService.validateAndConsumeResetToken(user, request.getResetToken());
        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);

        return ApiResponse.ok("Password reset successfully");
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
