package com.loanSystem.dto;

import lombok.*;
import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AnalystDashboardStatsDTO {
    private long totalPendingReviews;
    private long totalApprovedToday;
    private long totalRejectedToday;
    private double averageRiskScore;
    private long activeLoansCount;
    private double totalDisbursedAmount;
    private Map<String, Long> loanDistributionByStatus;
    private List<DataPoint> reviewTrend;
    private List<LoanDTO> recentApplications;
}
