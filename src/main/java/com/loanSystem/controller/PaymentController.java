package com.loanSystem.controller;

import com.loanSystem.dto.ApiResponse;
import com.loanSystem.dto.RazorpayOrderRequest;
import com.loanSystem.dto.RazorpayOrderResponse;
import com.loanSystem.dto.RazorpayPaymentVerificationRequest;
import com.loanSystem.service.RazorpayService;
import com.razorpay.RazorpayException;
import com.loanSystem.service.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
@CrossOrigin(originPatterns = "*")
public class PaymentController {

    private final RazorpayService razorpayService;
    private final EmailService emailService;

    @PostMapping("/create-order")
    @PreAuthorize("hasAnyRole('BORROWER','ADMIN')")
    public ResponseEntity<ApiResponse<RazorpayOrderResponse>> createOrder(@RequestBody RazorpayOrderRequest request) {
        try {
            log.info("Creating Razorpay order for amount: {} INR", request.getAmount());
            RazorpayOrderResponse order = razorpayService.createOrder(request);
            return ResponseEntity.ok(ApiResponse.success("Order created successfully", order));
        } catch (RazorpayException e) {
            log.error("Failed to create Razorpay order: {}", e.getMessage());
            return ResponseEntity.badRequest().body(ApiResponse.error("Failed to create payment order: " + e.getMessage()));
        }
    }

    @PostMapping("/verify")
    @PreAuthorize("hasAnyRole('BORROWER','ADMIN')")
    public ResponseEntity<ApiResponse<String>> verifyPayment(@RequestBody RazorpayPaymentVerificationRequest request) {
        try {
            log.info("Verifying Razorpay payment for order: {}", request.getRazorpayOrderId());
            boolean success = razorpayService.verifyAndProcessPayment(request);

            if (success) {
                return ResponseEntity.ok(ApiResponse.success("Payment verified and processed successfully", "SUCCESS"));
            } else {
                return ResponseEntity.badRequest().body(ApiResponse.error("Payment verification failed"));
            }
        } catch (Exception e) {
            log.error("Error verifying payment: {}", e.getMessage());
            return ResponseEntity.badRequest().body(ApiResponse.error("Payment verification error: " + e.getMessage()));
        }
    }

    @PostMapping("/test-email")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<String>> testEmail(@RequestParam String email) {
        try {
            emailService.sendEmail(email, "Test Email", "This is a test email from Loan Ledger payment system.");
            return ResponseEntity.ok(ApiResponse.success("Test email sent successfully", email));
        } catch (Exception e) {
            log.error("Error sending test email: {}", e.getMessage());
            return ResponseEntity.badRequest().body(ApiResponse.error("Failed to send test email: " + e.getMessage()));
        }
    }
}
