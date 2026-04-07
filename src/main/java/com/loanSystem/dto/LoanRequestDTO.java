package com.loanSystem.dto;

import com.loanSystem.enums.LoanRequestStatus;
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
public class LoanRequestDTO {
    private Long id;
    
    @NotNull(message = "Loan ID is required")
    private Long loanId;
    
    private Long borrowerId;
    private String borrowerName;
    private Long lenderId;
    private String lenderName;
    
    @NotNull(message = "Requested amount is required")
    @Min(value = 1000, message = "Minimum requested amount is 1000")
    private Double requestedAmount;
    
    @NotNull(message = "Tenure is required")
    @Min(value = 1, message = "Minimum tenure is 1 month")
    private Integer requestedTenure;
    
    private String purpose;
    private LoanRequestStatus status;
    private LocalDateTime createdAt;
}
