package com.loanSystem.service;

import com.loanSystem.dto.AuthRequest;
import com.loanSystem.dto.AuthResponse;
import com.loanSystem.dto.VerifyOtpRequest;
import com.loanSystem.entity.User;
import com.loanSystem.enums.Role;
import com.loanSystem.enums.UserStatus;
import com.loanSystem.repository.UserRepository;
import com.loanSystem.security.JwtUtil;
import com.loanSystem.util.PhoneUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final UserDetailsService userDetailsService;
    private final OtpService otpService;
    private final NotificationService notificationService;

    @Value("${otp.bypass.roles:}")
    private String otpBypassRoles;

    private Set<com.loanSystem.enums.Role> getOtpBypassRoleSet() {
        if (otpBypassRoles == null || otpBypassRoles.isBlank()) return Set.of();
        return Arrays.stream(otpBypassRoles.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .map(String::toUpperCase)
                .map(com.loanSystem.enums.Role::valueOf)
                .collect(Collectors.toSet());
    }

    public void sendRegisterOtp(String mobile) {
        String normalizedMobile = PhoneUtil.normalize(mobile);
        log.info("Sending registration OTP to {}", normalizedMobile);
        otpService.generateAndSendOtp(normalizedMobile, "REGISTER");
    }

    public void sendOtpForGenericPurpose(String mobile) {
        String normalizedMobile = PhoneUtil.normalize(mobile);
        log.info("Sending generic OTP to {}", normalizedMobile);
        otpService.generateAndSendOtp(normalizedMobile, "GENERIC");
    }

    public boolean verifyGenericOtp(String mobile, String otp) {
        String normalizedMobile = PhoneUtil.normalize(mobile);
        log.info("Verifying generic OTP for {}", normalizedMobile);
        return otpService.verifyOtp(normalizedMobile, otp, "GENERIC");
    }

    public AuthResponse completeRegistration(VerifyOtpRequest request) {
        String normalizedEmail = request.getEmail() != null ? request.getEmail().trim().toLowerCase() : null;
        String normalizedPhone = PhoneUtil.normalize(request.getPhone());
        log.info("AUTH_SERVICE: Processing registration for Email={}, Phone={}", normalizedEmail, normalizedPhone);

        if (normalizedEmail == null || normalizedEmail.isEmpty()) {
            throw new IllegalArgumentException("Email is required");
        }
        if (normalizedPhone == null || normalizedPhone.trim().isEmpty()) {
            throw new IllegalArgumentException("Phone number is required");
        }
        if (request.getPin() == null || request.getPin().trim().isEmpty()) {
            throw new IllegalArgumentException("PIN is required");
        }
        if (request.getRole() == null || request.getRole().trim().isEmpty()) {
            throw new IllegalArgumentException("Role is required");
        }

        // Validate OTP
        if (!otpService.verifyOtp(normalizedPhone, request.getOtp(), "REGISTER")) {
            throw new BadCredentialsException("Invalid or expired OTP code.");
        }
        
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new IllegalStateException("Email already registered: " + normalizedEmail);
        }
        if (userRepository.existsByMobile(normalizedPhone)) {
            throw new IllegalStateException("Mobile number already registered: " + normalizedPhone);
        }

        com.loanSystem.enums.Role userRole;
        try {
            userRole = com.loanSystem.enums.Role.valueOf(request.getRole().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid role provided");
        }

        if (request.getName() == null || request.getName().trim().isEmpty()) {
            throw new IllegalArgumentException("Name is required");
        }

        // Create User using setters
        User user = new User();
        user.setName(request.getName().trim());
        user.setEmail(normalizedEmail);
        user.setRole(userRole);
        user.setMobile(normalizedPhone);
        user.setMobileVerified(true);
        user.setStatus(UserStatus.ACTIVE);
        user.setApproved(userRole == com.loanSystem.enums.Role.BORROWER);

        // PIN-BASED CREDENTIAL STORAGE:
        // Use user.setPin() as per new requirements
        String inputPin = request.getPin().trim();
        user.setPin(passwordEncoder.encode(inputPin));
        
        // Legacy fields cleanup (optional but good for clarity)
        user.setPassword(null);
        user.setPinHash(null);

        userRepository.save(user);

        // Notify Admins of new registration
        notificationService.broadcastToRole(
            com.loanSystem.enums.Role.ADMIN,
            "👤 New User Registration: " + user.getName() + " (" + user.getRole() + ") registered today."
        );

        UserDetails userDetails = userDetailsService.loadUserByUsername(user.getEmail());
        String token = jwtUtil.generateToken(userDetails);

        return AuthResponse.builder()
                .token(token)
                .role(user.getRole().name())
                .email(user.getEmail())
                .name(user.getName())
                .userId(user.getId())
                .approved(user.isApproved())
                .build();
    }

    public AuthResponse login(AuthRequest request) {
        String email = request.getEmail() != null ? request.getEmail().trim().toLowerCase() : "";
        
        log.info("LOGIN ATTEMPT: {}", email);
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> {
                    log.warn("Login failed: User not found with email {}", email);
                    return new BadCredentialsException("User not found");
                });

        if (user.getStatus() == UserStatus.BLOCKED) {
            throw new IllegalStateException("Your account has been blocked. Contact admin.");
        }

        boolean isAdmin = user.getRole() == Role.ADMIN;

        // SPLIT AUTHENTICATION LOGIC:
        if (isAdmin) {
            // ADMIN Path: Password-based
            String inputPassword = request.getPassword() != null ? request.getPassword().trim() : "";
            log.info("Performing password-based authentication for admin user {}", email);
            if (!passwordEncoder.matches(inputPassword, user.getPassword())) {
                 log.warn("Admin login failed: Password mismatch for user {}", email);
                 throw new BadCredentialsException("Invalid admin credentials");
            }
        } else {
            // REGULAR USER Path: PIN-based
            String inputPin = request.getPin() != null ? request.getPin().trim() : "";
            log.info("Performing PIN-based authentication for regular user");
            if (!passwordEncoder.matches(inputPin, user.getPin())) {
                 log.warn("User login failed: PIN mismatch for user {}", email);
                 throw new BadCredentialsException("Invalid user credentials");
            }
        }

        // Admins bypass OTP after password verification
        if (isAdmin) {
            // Generate JWT immediately (bypass OTP for admin)
            UserDetails userDetails = userDetailsService.loadUserByUsername(user.getEmail());
            String token = jwtUtil.generateToken(userDetails);

            log.info("Admin login successful for {}", user.getEmail());
            return AuthResponse.builder()
                    .token(token)
                    .role(user.getRole().name())
                    .email(user.getEmail())
                    .name(user.getName())
                    .userId(user.getId())
                    .approved(true)
                    .otpRequired(false)
                    .build();
        } else {
            // REGULAR USER Path: initiate OTP flow
            // Lenders and Analysts must be approved by admin
            if ((user.getRole() == com.loanSystem.enums.Role.LENDER || user.getRole() == com.loanSystem.enums.Role.ANALYST) && !user.isApproved()) {
                throw new IllegalStateException("Your account is pending admin approval.");
            }

            // Optional OTP bypass for certain roles (local/dev convenience)
            if (getOtpBypassRoleSet().contains(user.getRole())) {
                UserDetails userDetails = userDetailsService.loadUserByUsername(user.getEmail());
                String token = jwtUtil.generateToken(userDetails);

                return AuthResponse.builder()
                        .token(token)
                        .role(user.getRole().name())
                        .email(user.getEmail())
                        .name(user.getName())
                        .userId(user.getId())
                        .approved(user.isApproved())
                        .otpRequired(false)
                        .mobile(user.getMobile())
                        .build();
            }

            // Credentials valid, initiate OTP flow for users
            otpService.generateAndSendOtp(PhoneUtil.normalize(user.getMobile()), "LOGIN");

            return AuthResponse.builder()
                    .otpRequired(true)
                    .mobile(user.getMobile())
                    .email(user.getEmail())
                    .build();
        }
    }

    public AuthResponse verifyLoginOtp(String mobile, String otp) {
        if (mobile == null || mobile.trim().isEmpty() || otp == null || otp.trim().isEmpty()) {
            throw new IllegalArgumentException("Mobile number and OTP are required");
        }
        String normalizedMobile = PhoneUtil.normalize(mobile);

        if (!otpService.verifyOtp(normalizedMobile, otp, "LOGIN")) {
            throw new BadCredentialsException("Invalid or expired OTP code.");
        }

        // Avoid "did not return a unique result" by explicitly detecting duplicates.
        var users = userRepository.findAllByMobile(normalizedMobile);
        if (users.isEmpty()) {
            throw new BadCredentialsException("User not found for this mobile number.");
        }
        if (users.size() > 1) {
            throw new IllegalStateException("Duplicate users found for this mobile number. Please contact support.");
        }
        User user = users.get(0);

        UserDetails userDetails = userDetailsService.loadUserByUsername(user.getEmail());
        String token = jwtUtil.generateToken(userDetails);

        return AuthResponse.builder()
                .token(token)
                .role(user.getRole().name())
                .email(user.getEmail())
                .name(user.getName())
                .userId(user.getId())
                .approved(user.isApproved())
                .build();
    }

    public void sendResetPinOtp(String mobile) {
        String normalizedMobile = PhoneUtil.normalize(mobile);
        if (normalizedMobile == null || normalizedMobile.isBlank()) {
            throw new IllegalArgumentException("Mobile number is required");
        }

        // Only allow reset for existing accounts
        if (!userRepository.existsByMobile(normalizedMobile)) {
            throw new IllegalStateException("No account found for this mobile number.");
        }

        otpService.generateAndSendOtp(normalizedMobile, "RESET_PIN");
    }

    public void resetPinWithOtp(String mobile, String otp, String newPin) {
        String normalizedMobile = PhoneUtil.normalize(mobile);
        if (normalizedMobile == null || normalizedMobile.isBlank()) {
            throw new IllegalArgumentException("Mobile number is required");
        }
        if (newPin == null || !newPin.trim().matches("^\\d{6}$")) {
            throw new IllegalArgumentException("PIN must be exactly 6 digits");
        }

        if (!otpService.verifyOtp(normalizedMobile, otp, "RESET_PIN")) {
            throw new BadCredentialsException("Invalid or expired OTP code.");
        }

        var users = userRepository.findAllByMobile(normalizedMobile);
        if (users.isEmpty()) {
            throw new IllegalStateException("No account found for this mobile number.");
        }
        if (users.size() > 1) {
            throw new IllegalStateException("Duplicate users found for this mobile number. Please contact support.");
        }

        User user = users.get(0);
        user.setPin(passwordEncoder.encode(newPin.trim()));
        // Optional cleanup: ensure legacy unused fields are not used.
        user.setPinHash(null);
        userRepository.save(user);
    }
}
