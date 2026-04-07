package com.loanSystem.mapper;
import com.loanSystem.dto.LoanRequestDTO;
import com.loanSystem.entity.LoanRequest;
import org.springframework.stereotype.Component;
@Component
public class LoanRequestMapper {
    public LoanRequestDTO toDTO(LoanRequest loanRequest) {
        if (loanRequest == null) return null;
        return LoanRequestDTO.builder()
                .id(loanRequest.getId())
                .loanId(loanRequest.getLoan() != null ? loanRequest.getLoan().getId() : null)
                .borrowerId(loanRequest.getBorrower() != null ? loanRequest.getBorrower().getId() : null)
                .borrowerName(loanRequest.getBorrower() != null ? loanRequest.getBorrower().getName() : null)
                .lenderId(loanRequest.getLender() != null ? loanRequest.getLender().getId() : null)
                .lenderName(loanRequest.getLender() != null ? loanRequest.getLender().getName() : null)
                .requestedAmount(loanRequest.getRequestedAmount())
                .requestedTenure(loanRequest.getRequestedTenure())
                .purpose(loanRequest.getPurpose())
                .status(loanRequest.getStatus())
                .createdAt(loanRequest.getCreatedAt())
                .build();
    }
}
