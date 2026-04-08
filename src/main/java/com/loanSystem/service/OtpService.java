package com.loanSystem.service;

import com.loanSystem.entity.OtpVerification;
import com.loanSystem.repository.OtpVerificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.security.SecureRandom;
import java.util.Optional;
import com.loanSystem.util.PhoneUtil;

@Slf4j
@Service
@RequiredArgsConstructor
public class OtpService {

    private final OtpVerificationRepository otpRepository;
    private final PasswordEncoder passwordEncoder;
    private final TwilioService twilioService;

    @Value("${otp.bypass.enabled:false}")
    private boolean otpBypassEnabled;

    private static final int OTP_EXPIRY_MINUTES = 5;
    private static final int MAX_ATTEMPTS = 3;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    public void generateAndSendOtp(String mobile, String purpose) {
        mobile = PhoneUtil.normalize(mobile);
        if (mobile == null || mobile.trim().isEmpty()) {
            throw new IllegalArgumentException("Mobile number is required");
        }

        // Rate limiting: 1 request per minute per mobile+purpose (bypassed in test mode)
        if (!otpBypassEnabled) {
            Optional<OtpVerification> lastOtp = otpRepository.findTopByMobileAndPurposeOrderByCreatedAtDesc(mobile, purpose);
            if (lastOtp.isPresent() && lastOtp.get().getCreatedAt().isAfter(LocalDateTime.now().minusMinutes(1))) {
                throw new IllegalStateException("Please wait at least 1 minute before requesting a new OTP.");
            }
        }

        // Generate 6-digit OTP or use fixed for bypass
        String otp;
        if (otpBypassEnabled) {
            otp = "123456"; // Fixed OTP for testing
        } else {
            otp = String.format("%06d", SECURE_RANDOM.nextInt(1000000));
        }
        
        // Store hashed OTP
        String otpHash = passwordEncoder.encode(otp);

        OtpVerification verification = OtpVerification.builder()
                .mobile(mobile)
                .otpHash(otpHash)
                .purpose(purpose)
                .expiresAt(LocalDateTime.now().plusMinutes(OTP_EXPIRY_MINUTES))
                .attempts(0)
                .verified(false)
                .build();

        otpRepository.save(verification);
        
        if (otpBypassEnabled) {
            log.info("OTP bypass enabled - Fixed OTP '123456' generated for mobile: {}, purpose: {}", mobile, purpose);
        } else {
            log.info("Generated OTP for mobile: {}, purpose: {}, expiry: {} minutes", mobile, purpose, OTP_EXPIRY_MINUTES);
            // Send via Twilio
            twilioService.sendOtp(mobile, otp);
        }
    }

    public boolean verifyOtp(String mobile, String otp, String purpose) {
        if (otpBypassEnabled) {
            log.info("OTP bypass enabled for testing - verification skipped for mobile: {}", mobile);
            return true;
        }

        if (mobile == null || otp == null) {
            throw new IllegalArgumentException("Mobile number and OTP are required for verification.");
        }
        mobile = PhoneUtil.normalize(mobile);

        // Find the most recent active OTP for this mobile and purpose
        OtpVerification verification = otpRepository.findTopByMobileAndPurposeOrderByCreatedAtDesc(mobile, purpose)
                .orElseThrow(() -> new IllegalArgumentException("No OTP requested for this mobile number."));

        if (verification.isVerified()) {
            throw new IllegalStateException("This OTP has already been used and verified.");
        }

        if (verification.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new IllegalStateException("This OTP has expired. Please request a new one.");
        }

        if (verification.getAttempts() >= MAX_ATTEMPTS) {
            throw new IllegalStateException("Maximum verification attempts exceeded. Please generate a new OTP.");
        }

        // Validate using hashed match
        if (passwordEncoder.matches(otp, verification.getOtpHash())) {
            verification.setVerified(true);
            otpRepository.save(verification);
            log.info("OTP verification successful for mobile: {}", mobile);
            return true;
        } else {
            verification.setAttempts(verification.getAttempts() + 1);
            otpRepository.save(verification);
            log.warn("Incorrect OTP attempt for mobile: {}. Attempt {} of {}", mobile, verification.getAttempts(), MAX_ATTEMPTS);
            return false;
        }
    }
}