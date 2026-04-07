package com.loanSystem.service;

import com.loanSystem.dto.*;
import com.loanSystem.entity.*;
import com.loanSystem.enums.LoanStatus;
import com.loanSystem.enums.EligibilityStatus;
import com.loanSystem.enums.Role;
import com.loanSystem.enums.RiskLevel;
import com.loanSystem.enums.PaymentStatus;
import com.loanSystem.exception.ResourceNotFoundException;
import com.loanSystem.mapper.*;
import com.loanSystem.repository.*;
import com.loanSystem.security.AuditAction;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AnalystService {

    private final LoanRepository loanRepository;
    private final UserRepository userRepository;
    private final AnalystReportRepository analystReportRepository;
    private final TransactionRepository transactionRepository;
    private final PaymentRepository paymentRepository;
    private final LoanMapper loanMapper;
    private final AnalystReportMapper analystReportMapper;
    private final NotificationService notificationService;

    /**
     * Retrieves loans that are currently awaiting an Analyst review.
     * Includes both Borrower-initiated (PENDING_ANALYST) and 
     * Lender-initiated (OFFER_ACCEPTED) applications.
     */
    @Transactional(readOnly = true)
    public List<LoanDTO> getLoansForReview() {
        log.info("Fetching loans for review: [PENDING_ANALYST, OFFER_ACCEPTED]");
        return loanRepository.findByStatusIn(Arrays.asList(LoanStatus.PENDING_ANALYST, LoanStatus.OFFER_ACCEPTED))
                .stream()
                .map(loanMapper::toDTO)
                .collect(Collectors.toList());
    }

    /**
     * Submits a detailed review report and updates the loan status accordingly.
     * Persistence is enforced after status update.
     */
    @Transactional
    @AuditAction("Submit Analyst Report")
    public AnalystReportDTO submitReport(@NonNull AnalystReportDTO reportDTO, @NonNull String analystEmail) {
        User analyst = userRepository.findByEmail(analystEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", analystEmail));

        Long loanId = reportDTO.getLoanId();
        if (loanId == null) {
            throw new IllegalArgumentException("Loan ID must not be null");
        }

        Loan loan = loanRepository.findById(loanId)
                .orElseThrow(() -> new ResourceNotFoundException("Loan", "id", loanId));

        if (loan.getStatus() != LoanStatus.PENDING_ANALYST && loan.getStatus() != LoanStatus.OFFER_ACCEPTED) {
            log.error("Review failed: Loan #{} is in {} status, not reviewable.", 
                    loan.getId(), loan.getStatus());
            throw new IllegalStateException("Loan is not in a reviewable status. Current: " + loan.getStatus());
        }

        if (analystReportRepository.existsByLoan(loan)) {
            throw new IllegalStateException("A report already exists for this loan");
        }

        AnalystReport report = AnalystReport.builder()
                .loan(loan)
                .analyst(analyst)
                .riskLevel(reportDTO.getRiskLevel())
                .eligibility(reportDTO.getEligibility())
                .comments(reportDTO.getComments())
                .build();

        analystReportRepository.save(report);
        log.info("Analyst [{}] submitted report for Loan #{} | Eligibility: {}", 
                analystEmail, loan.getId(), reportDTO.getEligibility());

        // Update Loan Status based on analyst decision
        if (EligibilityStatus.APPROVED == reportDTO.getEligibility()) {
            loan.setStatus(LoanStatus.VISIBLE_TO_LENDER);
            // Notify borrower of approval
            if (loan.getBorrower() != null) {
                notificationService.createNotification(
                    loan.getBorrower().getId(),
                    Role.BORROWER,
                    "🎉 Great news! Your loan application #" + loan.getId() + " has been approved by the analyst."
                );
            }
            // Broadcast to all lenders that a new loan is ready for funding
            notificationService.broadcastToRole(
                Role.LENDER,
                "💼 A new loan (₹" + loan.getAmount() + ") is available for funding. Loan #" + loan.getId()
            );
        } else if (EligibilityStatus.REJECTED == reportDTO.getEligibility()) {
            loan.setStatus(LoanStatus.REJECTED_BY_ANALYST);
            // Notify borrower of rejection
            if (loan.getBorrower() != null) {
                notificationService.createNotification(
                    loan.getBorrower().getId(),
                    Role.BORROWER,
                    "❌ Your loan application #" + loan.getId() + " was reviewed and rejected by the analyst."
                );
            }
        } else {
            loan.setStatus(LoanStatus.VISIBLE_TO_LENDER);
        }

        java.util.Objects.requireNonNull(loanRepository.save(loan));
        log.info("Loan #{} status persisted as {}", loan.getId(), loan.getStatus());

        return analystReportMapper.toDTO(report);
    }

    @Transactional(readOnly = true)
    public List<AnalystReportDTO> getMyReports(@NonNull String analystEmail) {
        User analyst = userRepository.findByEmail(analystEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", analystEmail));
        return analystReportRepository.findByAnalyst(analyst)
                .stream()
                .map(analystReportMapper::toDTO)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public AnalystReportDTO getReportByLoan(@NonNull Long loanId) {
        Loan loan = loanRepository.findById(loanId)
                .orElseThrow(() -> new ResourceNotFoundException("Loan", "id", loanId));
        AnalystReport report = analystReportRepository.findByLoan(loan)
                .orElseThrow(() -> new ResourceNotFoundException("AnalystReport", "loanId", loanId));
        return analystReportMapper.toDTO(report);
    }

    @Transactional(readOnly = true)
    public List<UserDTO> getAllBorrowers() {
        return userRepository.findByRole(Role.BORROWER)
                .stream()
                .map(u -> UserDTO.builder()
                        .id(u.getId())
                        .name(u.getName())
                        .email(u.getEmail())
                        .role(u.getRole())
                        .status(u.getStatus())
                        .createdAt(u.getCreatedAt())
                        .build())
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<UserDTO> getAllLenders() {
        return userRepository.findByRole(Role.LENDER)
                .stream()
                .map(u -> UserDTO.builder()
                        .id(u.getId())
                        .name(u.getName())
                        .email(u.getEmail())
                        .role(u.getRole())
                        .status(u.getStatus())
                        .createdAt(u.getCreatedAt())
                        .build())
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public AnalystDashboardStatsDTO getLoanSummary() {
        LocalDateTime todayStart = LocalDate.now().atStartOfDay();
        
        long pendingReviews = loanRepository.countByStatusIn(Arrays.asList(LoanStatus.PENDING_ANALYST, LoanStatus.OFFER_ACCEPTED));
        long approvedToday = analystReportRepository.countByReviewedAtAfter(todayStart);
        long rejectedToday = 0; // Simplified for now
        
        Double avgRisk = analystReportRepository.findAverageRiskScore();
        long activeLoans = loanRepository.countByStatus(LoanStatus.ACTIVE);
        
        double totalDisbursed = transactionRepository.findAll().stream()
                .filter(t -> "LOAN_DISBURSEMENT".equals(t.getTransactionType()))
                .mapToDouble(Transaction::getAmount)
                .sum();

        Map<String, Long> distribution = new HashMap<>();
        for (LoanStatus status : LoanStatus.values()) {
            distribution.put(status.name(), loanRepository.countByStatus(status));
        }

        List<LoanDTO> recent = loanRepository.findAll().stream()
                .sorted(Comparator.comparing(Loan::getUpdatedAt).reversed())
                .limit(5)
                .map(loanMapper::toDTO)
                .collect(Collectors.toList());

        return AnalystDashboardStatsDTO.builder()
                .totalPendingReviews(pendingReviews)
                .totalApprovedToday(approvedToday)
                .totalRejectedToday(rejectedToday)
                .averageRiskScore(avgRisk != null ? avgRisk : 0.0)
                .activeLoansCount(activeLoans)
                .totalDisbursedAmount(totalDisbursed)
                .loanDistributionByStatus(distribution)
                .recentApplications(recent)
                .reviewTrend(Collections.emptyList()) // Placeholder
                .build();
    }

    @Transactional(readOnly = true)
    public RiskAnalysisDTO getRiskAnalysis() {
        Map<String, Long> riskDist = new HashMap<>();
        for (RiskLevel level : RiskLevel.values()) {
            riskDist.put(level.name(), analystReportRepository.countByRiskLevel(level));
        }

        Map<String, Long> eligDist = new HashMap<>();
        for (EligibilityStatus status : EligibilityStatus.values()) {
            eligDist.put(status.name(), analystReportRepository.countByEligibility(status));
        }

        Double avgRisk = analystReportRepository.findAverageRiskScore();
        long highRisk = analystReportRepository.countByRiskLevel(RiskLevel.HIGH);

        return RiskAnalysisDTO.builder()
                .riskLevelDistribution(riskDist)
                .eligibilityDistribution(eligDist)
                .averageRiskLevel(avgRisk != null ? avgRisk : 0.0)
                .highRiskCount(highRisk)
                .build();
    }

    @Transactional(readOnly = true)
    public RepaymentTrendDTO getRepaymentTrends() {
        List<Transaction> payments = transactionRepository.findAll().stream()
                .filter(t -> "EMI_PAYMENT".equals(t.getTransactionType()))
                .collect(Collectors.toList());

        long onTime = paymentRepository.findAll().stream()
                .filter(p -> PaymentStatus.PAID.equals(p.getStatus()))
                .count();
        
        long late = paymentRepository.findAll().stream()
                .filter(p -> PaymentStatus.PAID.equals(p.getStatus()) && p.getPaidDate() != null && p.getPaidDate().isAfter(p.getDueDate()))
                .count();

        double totalRepaid = payments.stream().mapToDouble(Transaction::getAmount).sum();

        return RepaymentTrendDTO.builder()
                .monthlyRepayments(Collections.emptyList())
                .totalOnTimePayments(onTime)
                .totalLatePayments(late)
                .repaymentVelocity(totalRepaid / Math.max(1, onTime + late)) // Rough metric
                .build();
    }

    @Transactional(readOnly = true)
    public List<DataPoint> getUserActivityInsights() {
        // Simple insight: New users per day for the last 7 days
        LocalDateTime sevenDaysAgo = LocalDate.now().minusDays(7).atStartOfDay();
        List<User> newUsers = userRepository.findAll().stream()
                .filter(u -> u.getCreatedAt() != null && u.getCreatedAt().isAfter(sevenDaysAgo))
                .collect(Collectors.toList());

        Map<LocalDate, Long> counts = newUsers.stream()
                .collect(Collectors.groupingBy(u -> u.getCreatedAt().toLocalDate(), Collectors.counting()));

        List<DataPoint> insights = new ArrayList<>();
        counts.forEach((date, count) -> insights.add(new DataPoint(date.toString(), count.doubleValue())));
        insights.sort(Comparator.comparing(DataPoint::getLabel));
        
        return insights;
    }
}
