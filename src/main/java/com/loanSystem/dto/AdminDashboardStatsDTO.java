package com.loanSystem.dto;

import lombok.*;
import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminDashboardStatsDTO {
    private long totalUsers;
    private long totalActiveLoans;
    private long pendingUserApprovals;
    private long pendingLoanReviews;
    private double totalDisbursedAmount;
    private double totalRepaidAmount;
    private Map<String, Long> loanStatusDistribution;
    private List<DataPoint> userRegistrationTrend;
    private List<TransactionDTO> recentTransactions;
}
