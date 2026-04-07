package com.loanSystem.dto;
import com.loanSystem.enums.Role;
import jakarta.validation.constraints.*;
import lombok.Data;
@Data
public class RegisterRequest {
    @NotNull(message = "Name cannot be null")
    @NotBlank(message = "Name is required")
    @Size(min = 2, max = 100)
    private String name;
    @NotNull(message = "Email cannot be null")
    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email format")
    private String email;

    @Size(min = 6, message = "Password must be at least 6 characters")
    private String password;

    @NotNull(message = "Role is required")
    private Role role;

    @NotNull(message = "Mobile number cannot be null")
    @NotBlank(message = "Mobile number is required")
    @Pattern(regexp = "^\\+\\d{10,15}$", message = "Invalid mobile format (must start with + and have 10-15 digits)")
    private String mobile;
}
