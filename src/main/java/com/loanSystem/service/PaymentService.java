package com.loanSystem.service;

import com.loanSystem.dto.PaymentDTO;
import com.loanSystem.entity.Loan;
import com.loanSystem.exception.ResourceNotFoundException;
import com.loanSystem.mapper.PaymentMapper;
import com.loanSystem.repository.LoanRepository;
import com.loanSystem.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final LoanRepository loanRepository;
    private final PaymentMapper paymentMapper;

    public List<PaymentDTO> getPaymentsByLoan(Long loanId) {
        log.info("Fetching payment tracking for Loan #{}", loanId);
        Loan loan = loanRepository.findById(loanId)
                .orElseThrow(() -> new ResourceNotFoundException("Loan", "id", loanId));
        return paymentRepository.findByLoan(loan)
                .stream()
                .map(paymentMapper::toDTO)
                .collect(Collectors.toList());
    }
}
