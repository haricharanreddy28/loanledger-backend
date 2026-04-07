package com.loanSystem.dto;
import com.loanSystem.enums.LoanStatus;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class LoanDTO {
    private Long id;
    @NotNull(message = "Amount is required")
    @Min(value = 1000, message = "Minimum loan amount is 1000")
    private Double amount;
    @NotNull(message = "Interest rate is required")
    @DecimalMin(value = "0.1")
    @DecimalMax(value = "50.0")
    private Double interestRate;
    @NotNull(message = "Tenure is required")
    @Min(value = 1)
    @Max(value = 360)
    private Integer tenureMonths;
    private LoanStatus status;
    private String purpose;
    private String description;
    private Long lenderId;
    private String lenderName;
    private Long borrowerId;
    private String borrowerName;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Double emiAmount;
}
