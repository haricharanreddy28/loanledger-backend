package com.loanSystem.dto;

import lombok.Data;

@Data
public class RazorpayOrderRequest {
    private Double amount; // Amount in rupees
    private String currency = "INR";
    private String receipt;
    private Long loanId;
    private Long paymentId;
}