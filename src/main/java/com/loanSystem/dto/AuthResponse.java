package com.loanSystem.dto;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class AuthResponse {
    private String token;
    private String role;
    private String email;
    private String name;
    private Long userId;
    private boolean approved;
    private boolean otpRequired;
    private String mobile;
}
