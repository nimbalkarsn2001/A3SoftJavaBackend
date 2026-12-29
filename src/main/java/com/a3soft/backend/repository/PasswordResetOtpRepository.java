package com.a3soft.backend.repository;

import com.a3soft.backend.entity.PasswordResetOtp;
import com.a3soft.backend.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface PasswordResetOtpRepository extends JpaRepository<PasswordResetOtp, Long> {

    Optional<PasswordResetOtp> findTopByUserAndUsedFalseAndVerifiedFalseOrderByCreatedAtDesc(User user);

    Optional<PasswordResetOtp> findTopByUserAndUsedFalseAndVerifiedTrueOrderByCreatedAtDesc(User user);

    @Modifying
    @Query("UPDATE PasswordResetOtp o SET o.used = true WHERE o.user = :user AND o.used = false")
    void invalidateActiveOtpsForUser(@Param("user") User user);
}
