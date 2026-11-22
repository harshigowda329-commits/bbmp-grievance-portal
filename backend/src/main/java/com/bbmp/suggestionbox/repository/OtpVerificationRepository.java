package com.bbmp.suggestionbox.repository;

import com.bbmp.suggestionbox.entity.OtpVerification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Optional;

@Repository
public interface OtpVerificationRepository extends JpaRepository<OtpVerification, Long> {
    Optional<OtpVerification> findTopByMobileNumberOrderByCreatedAtDesc(String mobileNumber);

    @Query("SELECT COUNT(o) FROM OtpVerification o WHERE o.mobileNumber = :mobileNumber AND o.createdAt >= :since")
    long countRecentOtpRequests(String mobileNumber, LocalDateTime since);
}
