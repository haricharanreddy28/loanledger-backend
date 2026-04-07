package com.loanSystem.service;

import com.loanSystem.dto.LoanDTO;
import com.loanSystem.entity.Loan;
import com.loanSystem.repository.LoanRepository;
import com.loanSystem.exception.ResourceNotFoundException;
import com.loanSystem.enums.LoanStatus;
import com.loanSystem.mapper.LoanMapper;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class LoanService {

    private final LoanRepository loanRepository;
    private final LoanMapper loanMapper;

    public LoanDTO getLoanById(@NonNull Long id) {
        Loan loan = loanRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Loan", "id", id));
        return loanMapper.toDTO(loan);
    }

    public List<LoanDTO> getAllLoans() {
        return loanRepository.findAll()
                .stream()
                .map(loanMapper::toDTO)
                .collect(Collectors.toList());
    }

    public List<LoanDTO> getLoansByStatus(@NonNull LoanStatus status) {
        return loanRepository.findByStatus(status)
                .stream()
                .map(loanMapper::toDTO)
                .collect(Collectors.toList());
    }

    public List<LoanDTO> getPreOfferedLoans() {
        return loanRepository.findByLenderIsNull()
                .stream()
                .filter(loan -> loan.getStatus() == LoanStatus.PRE_OFFER_CREATED)
                .map(loanMapper::toDTO)
                .collect(Collectors.toList());
    }

    public Loan getLoanEntityById(@NonNull Long id) {
        return loanRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Loan", "id", id));
    }

    public void updateLoanStatus(@NonNull Long loanId, @NonNull LoanStatus newStatus) {
        Loan loan = getLoanEntityById(loanId);
        loan.setStatus(newStatus);
        loan.setUpdatedAt(LocalDateTime.now());
        loanRepository.save(loan);
    }
}
