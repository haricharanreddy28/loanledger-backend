package com.loanSystem.controller;

import com.loanSystem.dto.*;
import com.loanSystem.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@CrossOrigin(originPatterns = "*")
public class AuthController {

    private final AuthService authService;

    @PostMapping("/send-otp")
    public ResponseEntity<ApiResponse<String>> sendOtp(@Valid @RequestBody OtpSendRequest request) {
        log.info("Request to send OTP to mobile: {}", request.getMobile());
        authService.sendOtpForGenericPurpose(request.getMobile());
        return ResponseEntity.ok(ApiResponse.success("OTP sent successfully", request.getMobile()));
    }

    @PostMapping("/verify-otp")
    public ResponseEntity<ApiResponse<String>> verifyOtp(@Valid @RequestBody OtpVerifyRequest request) {
        log.info("Request to verify OTP for mobile: {}", request.getMobile());
        boolean isVerified = authService.verifyGenericOtp(request.getMobile(), request.getOtp());
        if (isVerified) {
            return ResponseEntity.ok(ApiResponse.success("OTP verified successfully", "true"));
        } else {
            return ResponseEntity.badRequest().body(ApiResponse.error("Invalid OTP"));
        }
    }

    @PostMapping("/register/send-otp")
    public ResponseEntity<ApiResponse<String>> sendRegisterOtp(@Valid @RequestBody OtpSendRequest request) {
        authService.sendRegisterOtp(request.getMobile());
        return ResponseEntity.ok(ApiResponse.success("OTP sent via SMS", request.getMobile()));
    }

    @PostMapping("/register/verify")
    public ResponseEntity<?> verify(@Valid @RequestBody VerifyOtpRequest request, org.springframework.validation.BindingResult result) {
        log.info("VERIFY REQUEST: {}", request);
        
        if (result.hasErrors()) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Validation failed: " + result.getAllErrors().get(0).getDefaultMessage()));
        }

        if (request.getOtp() == null || request.getOtp().trim().isEmpty()) {
            return ResponseEntity.badRequest().body("OTP cannot be null or empty");
        }
        
        // Ensure inputs are strictly trimmed
        request.setOtp(request.getOtp().trim());
        request.setEmail(request.getEmail().trim());

        try {
            AuthResponse response = authService.completeRegistration(request);
            return ResponseEntity.ok(ApiResponse.success("Registration successful", response));
        } catch (Exception e) {
            log.error("Verification failed: {}", e.getMessage());
            return ResponseEntity.badRequest().body(ApiResponse.error("Invalid OTP or missing data: " + e.getMessage()));
        }
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthResponse>> login(@Valid @RequestBody AuthRequest request) {
        AuthResponse response = authService.login(request);
        return ResponseEntity.ok(ApiResponse.success("Login step 1 success", response));
    }

    @PostMapping("/login/verify")
    public ResponseEntity<ApiResponse<AuthResponse>> verifyLogin(@Valid @RequestBody OtpVerifyRequest request) {
        log.info("Login Verify Request - Mobile: {}, OTP: {}", request.getMobile(), request.getOtp());
        AuthResponse response = authService.verifyLoginOtp(request.getMobile(), request.getOtp());
        return ResponseEntity.ok(ApiResponse.success("Login successful", response));
    }

    @PostMapping("/pin/reset/send-otp")
    public ResponseEntity<ApiResponse<String>> sendResetPinOtp(@Valid @RequestBody OtpSendRequest request) {
        authService.sendResetPinOtp(request.getMobile());
        return ResponseEntity.ok(ApiResponse.success("OTP sent via SMS", request.getMobile()));
    }

    @PostMapping("/pin/reset/confirm")
    public ResponseEntity<ApiResponse<String>> confirmResetPin(@Valid @RequestBody ResetPinRequest request) {
        authService.resetPinWithOtp(request.getMobile(), request.getOtp(), request.getNewPin());
        return ResponseEntity.ok(ApiResponse.success("PIN reset successful", "true"));
    }
}