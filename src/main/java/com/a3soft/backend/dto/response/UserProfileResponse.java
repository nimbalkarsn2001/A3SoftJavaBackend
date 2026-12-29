package com.a3soft.backend.dto.response;

import com.a3soft.backend.entity.User;

public record UserProfileResponse(
        Long id,
        String firstName,
        String lastName,
        String mobileNumber,
        String email,
        String addressLineOne,
        String addressLineTwo,
        String city,
        String state,
        String country,
        String postalCode,
        String role
) {
    public static UserProfileResponse from(User user) {
        return new UserProfileResponse(
                user.getId(),
                user.getFirstName(),
                user.getLastName(),
                user.getMobileNumber(),
                user.getEmail(),
                user.getAddressLineOne(),
                user.getAddressLineTwo(),
                user.getCity(),
                user.getState(),
                user.getCountry(),
                user.getPostalCode(),
                user.getRole()
        );
    }
}
