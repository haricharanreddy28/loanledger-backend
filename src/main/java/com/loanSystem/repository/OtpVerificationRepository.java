package com.loanSystem.repository;

import com.loanSystem.entity.OtpVerification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface OtpVerificationRepository extends JpaRepository<OtpVerification, Long> {
    Optional<OtpVerification> findTopByMobileAndPurposeOrderByCreatedAtDesc(String mobile, String purpose);
}
