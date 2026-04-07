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
public class LenderService {

        private final LoanRepository loanRepository;
        private final LoanRequestRepository loanRequestRepository;
        private final PaymentRepository paymentRepository;
        private final TransactionRepository transactionRepository;
        private final UserRepository userRepository;
        private final AnalystReportRepository analystReportRepository;
        private final LoanMapper loanMapper;
        private final LoanRequestMapper loanRequestMapper;
        private final PaymentMapper paymentMapper;
        private final TransactionMapper transactionMapper;
        private final EmiCalculatorService emiCalculatorService;
        private final NotificationService notificationService;

        /**
         * Lender starts the lender-initiated flow by creating a pre-offer.
         */
        @Transactional
        @AuditAction("Create Loan Offer")
        public LoanDTO createLoanOffer(@NonNull LoanDTO loanDTO, @NonNull String lenderEmail) {
                User lender = userRepository.findByEmail(lenderEmail)
                                .orElseThrow(() -> new ResourceNotFoundException("User", "email", lenderEmail));

                Loan loan = Loan.builder()
                                .amount(loanDTO.getAmount())
                                .interestRate(loanDTO.getInterestRate())
                                .tenureMonths(loanDTO.getTenureMonths())
                                .purpose(loanDTO.getPurpose())
                                .description(loanDTO.getDescription())
                                .status(LoanStatus.PRE_OFFER_CREATED)
                                .lender(lender)
                                .build();

                log.info("Saving pre-offer loan with status: {}", loan.getStatus());
                if (loan.getStatus() == null) {
                        throw new IllegalStateException("Loan status must not be null before saving!");
                }

                Loan saved = Objects.requireNonNull(loanRepository.save(loan));
                log.info("Lender [{}] created PRE-OFFER #{} | status={}",
                                lenderEmail, saved.getId(), saved.getStatus());

                // Notify Analysts of new offer that needs periodic review (or just for awareness)
                notificationService.broadcastToRole(
                    com.loanSystem.enums.Role.ANALYST,
                    "💰 Lender " + lender.getName() + " created a new Loan Offer #" + saved.getId() + " (₹" + saved.getAmount() + ")."
                );

                return loanMapper.toDTO(saved);
        }

        @Transactional(readOnly = true)
        public List<LoanDTO> getMyLoanOffers(@NonNull String lenderEmail) {
                User lender = userRepository.findByEmail(lenderEmail)
                                .orElseThrow(() -> new ResourceNotFoundException("User", "email", lenderEmail));
                return loanRepository.findByLender(lender)
                                .stream()
                                .map(loanMapper::toDTO)
                                .collect(Collectors.toList());
        }

        /**
         * Returns all loans approved by Analyst (status = APPROVED_BY_ANALYST).
         * Ready for lending action (funding).
         */
        @Transactional(readOnly = true)
        public List<LoanDTO> getApprovedLoans(@NonNull String lenderEmail) {
                User lender = userRepository.findByEmail(lenderEmail)
                                .orElseThrow(() -> new ResourceNotFoundException("User", "email", lenderEmail));
                log.info("Lender fetching all analyst-approved loans ready for funding");
                return loanRepository.findByStatus(LoanStatus.VISIBLE_TO_LENDER)
                                .stream()
                                .filter(loan -> loan.getLender() == null
                                                || loan.getLender().getId().equals(lender.getId()))
                                .map(loanMapper::toDTO)
                                .collect(Collectors.toList());
        }

        /**
         * Returns unassigned loans that reached APPROVED_BY_ANALYST.
         */
        @Transactional(readOnly = true)
        public List<LoanDTO> getLoansReadyForFunding() {
                return loanRepository.findByLenderIsNull()
                                .stream()
                                .filter(loan -> loan.getStatus() == LoanStatus.VISIBLE_TO_LENDER)
                                .map(loanMapper::toDTO)
                                .collect(Collectors.toList());
        }

        @Transactional(readOnly = true)
        public List<LoanRequestDTO> getBorrowerRequests(@NonNull String lenderEmail) {
                User lender = userRepository.findByEmail(lenderEmail)
                                .orElseThrow(() -> new ResourceNotFoundException("User", "email", lenderEmail));
                return loanRequestRepository.findByLender(lender)
                                .stream()
                                .map(loanRequestMapper::toDTO)
                                .collect(Collectors.toList());
        }

        /**
         * Lender funds the loan (approves application).
         * Moves to FUNDED_BY_LENDER.
         */
        @Transactional
        @AuditAction("Approve/Fund Loan")
        public LoanDTO approveLoan(@NonNull Long loanId, @NonNull String lenderEmail) {
                User lender = userRepository.findByEmail(lenderEmail)
                                .orElseThrow(() -> new ResourceNotFoundException("User", "email", lenderEmail));

                Loan loan = loanRepository.findById(loanId)
                                .orElseThrow(() -> new ResourceNotFoundException("Loan", "id", loanId));

                if (loan.getLender() != null && !loan.getLender().getId().equals(lender.getId())) {
                        throw new UnauthorizedException("You are not authorized to approve this loan");
                }

                // Loan must be VISIBLE_TO_LENDER or OFFER_ACCEPTED to be funded
                if (loan.getStatus() != LoanStatus.VISIBLE_TO_LENDER && loan.getStatus() != LoanStatus.OFFER_ACCEPTED) {
                        log.warn("Funding rejected: Loan #{} is status {}", loan.getId(), loan.getStatus());
                        throw new IllegalStateException(
                                        "Loan must be approved by Analyst first. Current status: " + loan.getStatus());
                }

                boolean hasReport = analystReportRepository.existsByLoan(loan);
                if (!hasReport) {
                        throw new IllegalStateException("Analyst report is mandatory before funding.");
                }

                loan.setLender(lender);
                loan.setStatus(LoanStatus.ACTIVE);
                Objects.requireNonNull(loanRepository.save(loan));
                log.info("Lender [{}] successfully funded Loan #{} | Disbursal Amount: ₹{}",
                                lenderEmail, loanId, loan.getAmount());

                generateEmiSchedule(loan);

                Transaction disbursement = Transaction.builder()
                                .loan(loan)
                                .sender(lender)
                                .receiver(loan.getBorrower())
                                .amount(loan.getAmount())
                                .transactionType("LOAN_DISBURSEMENT")
                                .description("Loan disbursement for Loan #" + loan.getId())
                                .build();
                java.util.Objects.requireNonNull(transactionRepository.save(disbursement));
                log.info("Recorded loan disbursement transaction for Loan #{}", loanId);

                // Notify borrower that loan has been funded
                if (loan.getBorrower() != null) {
                        notificationService.createNotification(
                                loan.getBorrower().getId(),
                                com.loanSystem.enums.Role.BORROWER,
                                "💰 Your loan #" + loanId + " of ₹" + loan.getAmount() + " has been funded! Your EMI schedule is now active."
                        );
                }
                // Notify lender of successful funding
                notificationService.createNotification(
                        lender.getId(),
                        com.loanSystem.enums.Role.LENDER,
                        "✅ You have successfully funded Loan #" + loanId + " (₹" + loan.getAmount() + "). EMI schedule generated."
                );

                return loanMapper.toDTO(loan);
        }

        @Transactional
        @AuditAction("Reject Loan Funding")
        public LoanDTO rejectLoan(@NonNull Long loanId, @NonNull String lenderEmail) {
                User lender = userRepository.findByEmail(lenderEmail)
                                .orElseThrow(() -> new ResourceNotFoundException("User", "email", lenderEmail));

                Loan loan = loanRepository.findById(loanId)
                                .orElseThrow(() -> new ResourceNotFoundException("Loan", "id", loanId));

                if (loan.getLender() != null && !loan.getLender().getId().equals(lender.getId())) {
                        throw new UnauthorizedException("You are not authorized to reject this loan");
                }

                loan.setStatus(LoanStatus.REJECTED_BY_ANALYST); // Usually rejected if they don't want to fund
                java.util.Objects.requireNonNull(loanRepository.save(loan));
                log.info("Lender [{}] rejected Loan #{}", lenderEmail, loanId);

                // Notify borrower that lender did not fund the loan
                if (loan.getBorrower() != null) {
                        notificationService.createNotification(
                                loan.getBorrower().getId(),
                                com.loanSystem.enums.Role.BORROWER,
                                "🔔 Unfortunately, Loan #" + loanId + " was not taken up for funding by the lender."
                        );
                }

                return loanMapper.toDTO(loan);
        }

        private void generateEmiSchedule(Loan loan) {
                double emi = emiCalculatorService.calculateEMI(
                                loan.getAmount(), loan.getInterestRate(), loan.getTenureMonths());
                log.info("Generating EMI schedule ({} months) for Loan #{} | Monthly EMI=₹{}",
                                loan.getTenureMonths(), loan.getId(), emi);

                LocalDate dueDate = LocalDate.now().plusMonths(1);
                for (int i = 1; i <= loan.getTenureMonths(); i++) {
                        Payment payment = Payment.builder()
                                        .loan(loan)
                                        .borrower(loan.getBorrower())
                                        .emiAmount(emi)
                                        .paidAmount(0.0)
                                        .dueDate(dueDate)
                                        .status(PaymentStatus.PENDING)
                                        .emiNumber(i)
                                        .build();
                        Payment savedPayment = java.util.Objects.requireNonNull(paymentRepository.save(payment));
                        log.debug("Generated EMI #{} for Loan #{} | ID: {}", i, loan.getId(), savedPayment.getId());
                        dueDate = dueDate.plusMonths(1);
                }
        }

        @Transactional(readOnly = true)
        public List<PaymentDTO> getLoanRepayments(@NonNull Long loanId, @NonNull String lenderEmail) {
                User lender = userRepository.findByEmail(lenderEmail)
                                .orElseThrow(() -> new ResourceNotFoundException("User", "email", lenderEmail));
                Loan loan = loanRepository.findById(loanId)
                                .orElseThrow(() -> new ResourceNotFoundException("Loan", "id", loanId));

                if (loan.getLender() != null && !loan.getLender().getId().equals(lender.getId())) {
                        throw new UnauthorizedException("Access denied to this loan's payments");
                }

                return paymentRepository.findByLoan(loan)
                                .stream()
                                .map(paymentMapper::toDTO)
                                .collect(Collectors.toList());
        }

        @Transactional(readOnly = true)
        public List<TransactionDTO> getMyTransactions(@NonNull String lenderEmail) {
                User lender = userRepository.findByEmail(lenderEmail)
                                .orElseThrow(() -> new ResourceNotFoundException("User", "email", lenderEmail));
                return transactionRepository.findBySenderOrReceiver(lender, lender)
                                .stream()
                                .map(transactionMapper::toDTO)
                                .collect(Collectors.toList());
        }

        public LenderDashboardStatsDTO getLenderStats(@NonNull String lenderEmail) {
                User lender = userRepository.findByEmail(lenderEmail)
                                .orElseThrow(() -> new ResourceNotFoundException("User", "email", lenderEmail));
                
                List<Loan> myLoans = loanRepository.findByLender(lender);
                
                double totalInvestment = myLoans.stream()
                                .filter(l -> l.getStatus() != LoanStatus.PRE_OFFER_CREATED && l.getStatus() != LoanStatus.OFFER_ACCEPTED)
                                .mapToDouble(Loan::getAmount)
                                .sum();
                                
                double totalInterestEarned = transactionRepository.findBySenderOrReceiver(lender, lender).stream()
                                .filter(t -> "EMI_PAYMENT".equals(t.getTransactionType()) && t.getReceiver().getId().equals(lender.getId()))
                                .mapToDouble(com.loanSystem.entity.Transaction::getAmount)
                                .sum() - totalInvestment;
                                
                if (totalInterestEarned < 0) totalInterestEarned = 0;

                long activeCount = myLoans.stream().filter(l -> l.getStatus() == LoanStatus.ACTIVE).count();
                long completedCount = myLoans.stream().filter(l -> l.getStatus() == LoanStatus.COMPLETED).count();
                long pendingRequests = loanRequestRepository.findByLender(lender).stream()
                                .filter(r -> LoanRequestStatus.PENDING.equals(r.getStatus()))
                                .count();

                List<LoanDTO> recentLoans = myLoans.stream()
                                .sorted((a, b) -> b.getId().compareTo(a.getId()))
                                .limit(5)
                                .map(loanMapper::toDTO)
                                .collect(Collectors.toList());

                return LenderDashboardStatsDTO.builder()
                                .totalInvestment(totalInvestment)
                                .totalInterestEarned(totalInterestEarned)
                                .activeLoansCount(activeCount)
                                .completedLoansCount(completedCount)
                                .pendingRequestsCount(pendingRequests)
                                .recentFundedLoans(recentLoans)
                                .monthlyEarningTrend(java.util.Collections.emptyList())
                                .build();
        }
}
