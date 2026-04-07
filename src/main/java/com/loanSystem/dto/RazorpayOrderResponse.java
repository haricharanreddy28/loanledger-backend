package com.loanSystem.dto;

import lombok.Data;

@Data
public class RazorpayOrderResponse {
    private String id; // Razorpay Order ID
    private String entity;
    private Double amount;
    private String amountPaid;
    private String amountDue;
    private String currency;
    private String receipt;
    private String offerId;
    private String status;
    private Long attempts;
    private String[] notes;
    private Long createdAt;
}