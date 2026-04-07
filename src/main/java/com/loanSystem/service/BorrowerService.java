package com.loanSystem.service;

import com.loanSystem.dto.*;
import com.loanSystem.entity.*;
import com.loanSystem.enums.LoanRequestStatus;
import com.loanSystem.enums.LoanStatus;
import com.loanSystem.enums.PaymentStatus;
import com.loanSystem.exception.ResourceNotFoundException;
import com.loanSystem.exception.UnauthorizedException;
import com.loanSystem.mapper.*;
import com.loanSystem.repository.*;
import com.loanSystem.security.AuditAction;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class BorrowerService {

    private final LoanRepository loanRepository;
    private final LoanRequestRepository loanRequestRepository;
    private final UserRepository userRepository;
    private final PaymentRepository paymentRepository;
    private final TransactionRepository transactionRepository;
    private final LoanMapper loanMapper;
    private final LoanRequestMapper loanRequestMapper;
    private final PaymentMapper paymentMapper;
    private final TransactionMapper transactionMapper;
    private final NotificationService notificationService;

    /**
     * Borrower applies for a custom loan.
     * Initial status -> PENDING_ANALYST
     */
    @Transactional
    @AuditAction("Loan Application (Custom)")
    public LoanDTO applyCustomLoan(@NonNull LoanDTO loanDTO, @NonNull String borrowerEmail) {
        User borrower = userRepository.findByEmail(borrowerEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", borrowerEmail));

        Loan loan = Loan.builder()
                .amount(loanDTO.getAmount())
                .interestRate(loanDTO.getInterestRate())
                .tenureMonths(loanDTO.getTenureMonths())
                .purpose(loanDTO.getPurpose())
                .description(loanDTO.getDescription())
                .status(LoanStatus.PENDING_ANALYST)
                .borrower(borrower)
                .build();

        log.info("Saving custom loan with status: {}", loan.getStatus());
        if (loan.getStatus() == null) {
            throw new IllegalStateException("Loan status must not be null before saving!");
        }

        Loan saved = Objects.requireNonNull(loanRepository.save(loan));
        log.info("Borrower [{}] successfully applied for custom loan #{} (₹{}) | Status: PENDING_ANALYST", 
                borrowerEmail, saved.getId(), saved.getAmount());

        // Notify Analysts of new application
        notificationService.broadcastToRole(
            com.loanSystem.enums.Role.ANALYST,
            "📑 New Loan Application #" + saved.getId() + " from " + borrower.getName() + " (₹" + saved.getAmount() + ") is pending review."
        );

        return loanMapper.toDTO(saved);
    }

    /**
     * Borrower accepts a pre-offered lender loan.
     * Moves from PRE_OFFER_CREATED to OFFER_ACCEPTED.
     */
    @Transactional
    @AuditAction("Loan Offer Acceptance")
    public LoanRequestDTO applyForPreOfferedLoan(@NonNull LoanRequestDTO requestDTO, @NonNull String borrowerEmail) {
        User borrower = userRepository.findByEmail(borrowerEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", borrowerEmail));

        Long loanId = requestDTO.getLoanId();
        if (loanId == null) {
            throw new IllegalArgumentException("Loan ID must not be null");
        }

        Loan loan = loanRepository.findById(loanId)
                .orElseThrow(() -> new ResourceNotFoundException("Loan", "id", loanId));

        if (loan.getStatus() != LoanStatus.PRE_OFFER_CREATED) {
            log.warn("Application failed: Loan #{} is status {}, not PRE_OFFER_CREATED", 
                    loan.getId(), loan.getStatus());
            throw new IllegalStateException("This loan offer is not available for application.");
        }

        LoanRequest loanRequest = LoanRequest.builder()
                .loan(loan)
                .borrower(borrower)
                .lender(loan.getLender())
                .requestedAmount(requestDTO.getRequestedAmount())
                .requestedTenure(requestDTO.getRequestedTenure())
                .purpose(requestDTO.getPurpose())
                .status(LoanRequestStatus.PENDING)
                .build();

        java.util.Objects.requireNonNull(loanRequestRepository.save(loanRequest));
        
        loan.setBorrower(borrower);
        loan.setStatus(com.loanSystem.enums.LoanStatus.OFFER_ACCEPTED);
        java.util.Objects.requireNonNull(loanRepository.save(loan));

        log.info("Borrower [{}] accepted pre-offered loan #{} | Status=OFFER_ACCEPTED", 
                borrowerEmail, loan.getId());
        return loanRequestMapper.toDTO(loanRequest);
    }

    @Transactional(readOnly = true)
    public List<LoanDTO> getMyLoans(@NonNull String borrowerEmail) {
        User borrower = userRepository.findByEmail(borrowerEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", borrowerEmail));
        return loanRepository.findByBorrower(borrower)
                .stream()
                .map(loanMapper::toDTO)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<PaymentDTO> getMyPayments(@NonNull String borrowerEmail) {
        User borrower = userRepository.findByEmail(borrowerEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", borrowerEmail));
        return paymentRepository.findByBorrower(borrower)
                .stream()
                .map(paymentMapper::toDTO)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<PaymentDTO> getEmiSchedule(@NonNull Long loanId, @NonNull String borrowerEmail) {
        User borrower = userRepository.findByEmail(borrowerEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", borrowerEmail));
        Loan loan = loanRepository.findById(loanId)
                .orElseThrow(() -> new ResourceNotFoundException("Loan", "id", loanId));

        if (!loan.getBorrower().getId().equals(borrower.getId())) {
            throw new UnauthorizedException("You are not authorized to view this loan's EMI schedule");
        }

        return paymentRepository.findByLoan(loan)
                .stream()
                .map(paymentMapper::toDTO)
                .collect(Collectors.toList());
    }

    /**
     * Records a payment against an EMI and checks if the loan is fully repaid.
     * Completes into status COMPLETED.
     */
    @Transactional
    @AuditAction("EMI Payment")
    public PaymentDTO makePayment(@NonNull Long paymentId, @NonNull String borrowerEmail) {
        User borrower = userRepository.findByEmail(borrowerEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", borrowerEmail));

        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment", "id", paymentId));

        if (!payment.getBorrower().getId().equals(borrower.getId())) {
            throw new UnauthorizedException("You are not authorized to make this payment");
        }

        if (PaymentStatus.PAID.equals(payment.getStatus())) {
            throw new IllegalStateException("This payment has already been made.");
        }

        payment.setPaidAmount(payment.getEmiAmount());
        payment.setPaidDate(LocalDate.now());
        payment.setStatus(PaymentStatus.PAID);
        paymentRepository.save(payment);
        log.info("Borrower [{}] successfully paid EMI #{} for Loan #{} | Amount: ₹{}", 
                borrowerEmail, payment.getEmiNumber(), payment.getLoan().getId(), payment.getEmiAmount());

        Transaction transaction = Transaction.builder()
                .loan(payment.getLoan())
                .payment(payment)
                .sender(borrower)
                .receiver(payment.getLoan().getLender())
                .amount(payment.getEmiAmount())
                .transactionType("EMI_PAYMENT")
                .description("EMI Payment #" + payment.getEmiNumber() + " for Loan #" + payment.getLoan().getId())
                .build();
                java.util.Objects.requireNonNull(transactionRepository.save(transaction));
        log.info("Recorded EMI payment transaction for Loan #{}", payment.getLoan().getId());

        // Check if all EMIs are paid -> COMPLETED
        List<Payment> allPayments = paymentRepository.findByLoan(payment.getLoan());
        boolean allPaid = allPayments.stream().allMatch(p -> PaymentStatus.PAID.equals(p.getStatus()));
        if (allPaid) {
            Loan loanToComplete = Objects.requireNonNull(payment.getLoan());
            loanToComplete.setStatus(LoanStatus.COMPLETED);
            loanRepository.save(loanToComplete);
            log.info("Loan #{} is fully repaid! Transitioned to COMPLETED", loanToComplete.getId());
            // Notify both parties of completion
            notificationService.createNotification(
                    borrower.getId(),
                    com.loanSystem.enums.Role.BORROWER,
                    "🎉 Congratulations! Loan #" + payment.getLoan().getId() + " is fully repaid. Your account is clear!"
            );
            if (payment.getLoan().getLender() != null) {
                notificationService.createNotification(
                        payment.getLoan().getLender().getId(),
                        com.loanSystem.enums.Role.LENDER,
                        "✅ Loan #" + payment.getLoan().getId() + " has been fully repaid by the borrower."
                );
            }
        } else {
            // Regular EMI payment notification
            notificationService.createNotification(
                    borrower.getId(),
                    com.loanSystem.enums.Role.BORROWER,
                    "✅ EMI #" + payment.getEmiNumber() + " for Loan #" + payment.getLoan().getId() + " of ₹" + payment.getEmiAmount() + " paid successfully."
            );
            if (payment.getLoan().getLender() != null) {
                notificationService.createNotification(
                        payment.getLoan().getLender().getId(),
                        com.loanSystem.enums.Role.LENDER,
                        "💳 EMI #" + payment.getEmiNumber() + " received for Loan #" + payment.getLoan().getId() + " — ₹" + payment.getEmiAmount() + " from borrower."
                );
            }
        }

        return paymentMapper.toDTO(payment);
    }

    /**
     * Pays the next pending EMI for the given loan.
     */
    @Transactional
    public PaymentDTO makePaymentByLoan(@NonNull Long loanId, @NonNull String borrowerEmail) {
        Loan loan = loanRepository.findById(loanId)
                .orElseThrow(() -> new ResourceNotFoundException("Loan", "id", loanId));
        
        Payment nextPending = paymentRepository.findByLoanAndStatus(loan, PaymentStatus.PENDING)
                .stream()
                .min((a, b) -> Integer.compare(a.getEmiNumber(), b.getEmiNumber()))
                .orElseThrow(() -> new IllegalStateException("No pending EMIs found for Loan #" + loanId));

        return makePayment(nextPending.getId(), borrowerEmail);
    }

    @Transactional(readOnly = true)
    public List<TransactionDTO> getMyTransactions(@NonNull String borrowerEmail) {
        User borrower = userRepository.findByEmail(borrowerEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", borrowerEmail));
        return transactionRepository.findBySenderOrReceiver(borrower, borrower)
                .stream()
                .map(transactionMapper::toDTO)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<LoanDTO> getAvailableLoanOffers() {
        return loanRepository.findByBorrowerIsNull()
                .stream()
                .filter(loan -> loan.getStatus() == LoanStatus.PRE_OFFER_CREATED)
                .filter(loan -> loan.getAmount() != null && loan.getInterestRate() != null && loan.getTenureMonths() != null)
                .map(loanMapper::toDTO)
                .collect(Collectors.toList());
    }

    public BorrowerDashboardStatsDTO getBorrowerStats(@NonNull String borrowerEmail) {
        User borrower = userRepository.findByEmail(borrowerEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", borrowerEmail));

        List<Loan> myLoans = loanRepository.findByBorrower(borrower);
        
        double totalBorrowed = myLoans.stream()
                .filter(l -> l.getStatus() == LoanStatus.ACTIVE || l.getStatus() == LoanStatus.COMPLETED)
                .mapToDouble(Loan::getAmount)
                .sum();
                
        double totalRepaid = transactionRepository.findBySenderOrReceiver(borrower, borrower).stream()
                .filter(t -> "EMI_PAYMENT".equals(t.getTransactionType()) && t.getSender().getId().equals(borrower.getId()))
                .mapToDouble(com.loanSystem.entity.Transaction::getAmount)
                .sum();

        int activeCount = (int) myLoans.stream().filter(l -> l.getStatus() == LoanStatus.ACTIVE).count();
        
        List<Payment> pendingEmis = paymentRepository.findByBorrower(borrower).stream()
                .filter(p -> PaymentStatus.PENDING.equals(p.getStatus()))
                .sorted((a, b) -> a.getDueDate().compareTo(b.getDueDate()))
                .collect(Collectors.toList());
                
        PaymentDTO nextEmi = pendingEmis.isEmpty() ? null : paymentMapper.toDTO(pendingEmis.get(0));
        List<PaymentDTO> upcomingEmis = pendingEmis.stream()
                .limit(5)
                .map(paymentMapper::toDTO)
                .collect(Collectors.toList());

        List<TransactionDTO> recentPayments = transactionRepository.findBySenderOrReceiver(borrower, borrower).stream()
                .filter(t -> "EMI_PAYMENT".equals(t.getTransactionType()))
                .sorted((a, b) -> b.getId().compareTo(a.getId()))
                .limit(10)
                .map(transactionMapper::toDTO)
                .collect(Collectors.toList());

        return BorrowerDashboardStatsDTO.builder()
                .totalBorrowed(totalBorrowed)
                .totalRepaid(totalRepaid)
                .currentOutstandings(java.lang.Math.max(0, totalBorrowed - totalRepaid)) // Rough estimate
                .activeLoans(activeCount)
                .nextEmi(nextEmi)
                .upcomingEmis(upcomingEmis)
                .recentPayments(recentPayments)
                .repaymentTrend(java.util.Collections.emptyList())
                .build();
    }
}
