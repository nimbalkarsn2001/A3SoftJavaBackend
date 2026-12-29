package com.a3soft.backend.service;

import com.a3soft.backend.dto.request.ForgotPasswordRequest;
import com.a3soft.backend.dto.request.LoginRequest;
import com.a3soft.backend.dto.request.ResetPasswordRequest;
import com.a3soft.backend.dto.request.SignupRequest;
import com.a3soft.backend.dto.response.ApiResponse;
import com.a3soft.backend.dto.response.AuthResponse;
import com.a3soft.backend.entity.User;
import com.a3soft.backend.exception.BadRequestException;
import com.a3soft.backend.exception.DuplicateResourceException;
import com.a3soft.backend.repository.UserRepository;
import com.a3soft.backend.security.JwtService;
import com.a3soft.backend.service.impl.AuthServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Base64;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    private static final String TEST_SECRET = Base64.getEncoder()
            .encodeToString("auth-service-unit-test-secret-32-bytes!".getBytes());

    @Mock
    private UserRepository userRepository;

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private OtpService otpService;

    private JwtService jwtService;
    private PasswordEncoder passwordEncoder;
    private AuthServiceImpl authService;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService(TEST_SECRET, 3_600_000L);
        passwordEncoder = new BCryptPasswordEncoder();
        authService = new AuthServiceImpl(
                userRepository, passwordEncoder, authenticationManager, jwtService, otpService
        );
    }

    @Test
    void signupHashesPasswordAndNormalizesEmail() {
        SignupRequest request = validSignupRequest();
        request.setEmail("  John@Example.COM ");

        when(userRepository.existsByEmailIgnoreCase("john@example.com")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        ApiResponse response = authService.signup(request);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        User saved = captor.getValue();

        assertTrue(response.success());
        assertEquals("john@example.com", saved.getEmail());
        assertNotEquals("Secret@123", saved.getPasswordHash());
        assertTrue(passwordEncoder.matches("Secret@123", saved.getPasswordHash()));
    }

    @Test
    void signupRejectsMismatchedPasswords() {
        SignupRequest request = validSignupRequest();
        request.setConfirmpassword("Different@123");

        assertThrows(BadRequestException.class, () -> authService.signup(request));
        verify(userRepository, never()).save(any());
    }

    @Test
    void signupRejectsDuplicateEmail() {
        SignupRequest request = validSignupRequest();
        when(userRepository.existsByEmailIgnoreCase("john@example.com")).thenReturn(true);

        assertThrows(DuplicateResourceException.class, () -> authService.signup(request));
        verify(userRepository, never()).save(any());
    }

    @Test
    void loginReturnsJwtResponse() {
        LoginRequest request = new LoginRequest();
        request.setEmail("john@example.com");
        request.setPassword("Secret@123");

        UserDetails principal = new org.springframework.security.core.userdetails.User(
                "john@example.com", "hashed", List.of(new SimpleGrantedAuthority("ROLE_USER"))
        );
        Authentication auth = new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());

        User user = new User();
        user.setEmail("john@example.com");
        user.setFirstName("John");
        user.setLastName("Johnson");
        user.setRole("ROLE_USER");

        when(authenticationManager.authenticate(any())).thenReturn(auth);
        when(userRepository.findByEmailIgnoreCase("john@example.com")).thenReturn(Optional.of(user));

        AuthResponse response = authService.login(request);

        assertTrue(response.success());
        assertEquals("john@example.com", jwtService.extractUsername(response.token()));
        assertTrue(jwtService.isTokenValid(response.token(), principal));
        assertEquals("Bearer", response.tokenType());
        assertEquals(3600L, response.expiresIn());
        assertEquals("john@example.com", response.email());
    }

    @Test
    void forgotPasswordDoesNotRevealUnknownEmail() {
        ForgotPasswordRequest request = new ForgotPasswordRequest();
        request.setEmail("unknown@example.com");
        when(userRepository.findByEmailIgnoreCase("unknown@example.com")).thenReturn(Optional.empty());

        ApiResponse response = authService.forgotPassword(request);

        assertTrue(response.success());
        verify(otpService, never()).generateAndSendOtp(any());
    }

    @Test
    void resetPasswordUpdatesEncodedPassword() {
        ResetPasswordRequest request = new ResetPasswordRequest();
        request.setEmail("john@example.com");
        request.setResetToken("reset-token");
        request.setNewPassword("NewPass@123");
        request.setConfirmPassword("NewPass@123");

        User user = new User();
        user.setEmail("john@example.com");
        user.setEnabled(true);
        user.setPasswordHash(passwordEncoder.encode("OldPass@123"));

        when(userRepository.findByEmailIgnoreCase("john@example.com")).thenReturn(Optional.of(user));

        ApiResponse response = authService.resetPassword(request);

        assertTrue(response.success());
        verify(otpService).validateAndConsumeResetToken(user, "reset-token");
        assertTrue(passwordEncoder.matches("NewPass@123", user.getPasswordHash()));
        verify(userRepository).save(user);
    }

    private SignupRequest validSignupRequest() {
        SignupRequest req = new SignupRequest();
        req.setFirstName("John");
        req.setLastName("Johnson");
        req.setMobileNumber("+91 8899889988");
        req.setEmail("john@example.com");
        req.setPassword("Secret@123");
        req.setConfirmpassword("Secret@123");
        req.setAddressLineOne("Flat 101");
        req.setCity("Pune");
        req.setState("Maharashtra");
        req.setCountry("India");
        req.setPostalCode("411001");
        return req;
    }
}
