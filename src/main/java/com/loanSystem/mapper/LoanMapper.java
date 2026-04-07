package com.loanSystem.mapper;
import com.loanSystem.dto.LoanDTO;
import com.loanSystem.entity.Loan;
import com.loanSystem.service.EmiCalculatorService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
@Component
@RequiredArgsConstructor
public class LoanMapper {
    private final EmiCalculatorService emiCalculatorService;
    public LoanDTO toDTO(Loan loan) {
        if (loan == null) return null;
        double emi = emiCalculatorService.calculateEMI(
                loan.getAmount(), loan.getInterestRate(), loan.getTenureMonths()
        );
        return LoanDTO.builder()
                .id(loan.getId())
                .amount(loan.getAmount())
                .interestRate(loan.getInterestRate())
                .tenureMonths(loan.getTenureMonths())
                .status(loan.getStatus())
                .purpose(loan.getPurpose())
                .description(loan.getDescription())
                .lenderId(loan.getLender() != null ? loan.getLender().getId() : null)
                .lenderName(loan.getLender() != null ? loan.getLender().getName() : null)
                .borrowerId(loan.getBorrower() != null ? loan.getBorrower().getId() : null)
                .borrowerName(loan.getBorrower() != null ? loan.getBorrower().getName() : null)
                .createdAt(loan.getCreatedAt())
                .updatedAt(loan.getUpdatedAt())
                .emiAmount(emi)
                .build();
    }
}
