package com.a3soft.backend.service;

import com.a3soft.backend.dto.request.ForgotPasswordRequest;
import com.a3soft.backend.dto.request.LoginRequest;
import com.a3soft.backend.dto.request.ResetPasswordRequest;
import com.a3soft.backend.dto.request.SignupRequest;
import com.a3soft.backend.dto.request.VerifyOtpRequest;
import com.a3soft.backend.dto.response.ApiResponse;
import com.a3soft.backend.dto.response.AuthResponse;
import com.a3soft.backend.dto.response.OtpVerifyResponse;

public interface AuthService {

    ApiResponse signup(SignupRequest request);

    AuthResponse login(LoginRequest request);

    ApiResponse forgotPassword(ForgotPasswordRequest request);

    OtpVerifyResponse verifyOtp(VerifyOtpRequest request);

    ApiResponse resetPassword(ResetPasswordRequest request);
}
