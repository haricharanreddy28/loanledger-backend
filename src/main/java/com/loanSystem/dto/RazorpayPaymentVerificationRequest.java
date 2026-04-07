package com.loanSystem.dto;

import lombok.Data;

@Data
public class RazorpayPaymentVerificationRequest {
    private String razorpayOrderId;
    private String razorpayPaymentId;
    private String razorpaySignature;
    private Long loanId;
    private Long paymentId;
}