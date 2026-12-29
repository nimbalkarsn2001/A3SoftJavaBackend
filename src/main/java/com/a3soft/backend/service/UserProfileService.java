package com.a3soft.backend.service;

import com.a3soft.backend.dto.request.UpdateProfileRequest;
import com.a3soft.backend.dto.response.UserProfileResponse;

public interface UserProfileService {

    UserProfileResponse getProfile(String email);

    UserProfileResponse updateProfile(String email, UpdateProfileRequest request);
}
