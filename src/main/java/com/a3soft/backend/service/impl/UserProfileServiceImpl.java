package com.a3soft.backend.service.impl;

import com.a3soft.backend.dto.request.UpdateProfileRequest;
import com.a3soft.backend.dto.response.UserProfileResponse;
import com.a3soft.backend.entity.User;
import com.a3soft.backend.exception.ResourceNotFoundException;
import com.a3soft.backend.repository.UserRepository;
import com.a3soft.backend.service.UserProfileService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserProfileServiceImpl implements UserProfileService {

    private final UserRepository userRepository;

    public UserProfileServiceImpl(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public UserProfileResponse getProfile(String email) {
        User user = findUserByEmail(email);
        return UserProfileResponse.from(user);
    }

    @Override
    @Transactional
    public UserProfileResponse updateProfile(String email, UpdateProfileRequest request) {
        User user = findUserByEmail(email);
        user.setFirstName(request.getFirstName().trim());
        user.setLastName(request.getLastName().trim());
        user.setMobileNumber(trimToNull(request.getMobileNumber()));
        user.setAddressLineOne(trimToNull(request.getAddressLineOne()));
        user.setAddressLineTwo(trimToNull(request.getAddressLineTwo()));
        user.setCity(trimToNull(request.getCity()));
        user.setState(trimToNull(request.getState()));
        user.setCountry(trimToNull(request.getCountry()));
        user.setPostalCode(trimToNull(request.getPostalCode()));

        return UserProfileResponse.from(userRepository.save(user));
    }

    private User findUserByEmail(String email) {
        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("User profile not found"));
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
