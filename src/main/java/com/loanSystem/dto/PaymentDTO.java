package com.loanSystem.dto;

import com.loanSystem.enums.PaymentStatus;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDate;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class PaymentDTO {
    private Long id;
    
    @NotNull(message = "Loan ID is required")
    private Long loanId;
    
    private Long borrowerId;
    private String borrowerName;
    
    @NotNull(message = "EMI Amount is required")
    @Min(value = 0)
    private Double emiAmount;
    
    private Double paidAmount;
    private LocalDate dueDate;
    private LocalDate paidDate;
    private PaymentStatus status;
    private Integer emiNumber;
}
