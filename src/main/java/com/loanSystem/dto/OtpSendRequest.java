package com.loanSystem.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class OtpSendRequest {
    @NotBlank(message = "Mobile number is required")
    private String mobile;
}
