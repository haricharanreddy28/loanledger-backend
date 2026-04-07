package com.loanSystem.dto;

import lombok.*;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LenderDashboardStatsDTO {
    private double totalInvestment;
    private double totalInterestEarned;
    private long activeLoansCount;
    private long completedLoansCount;
    private long pendingRequestsCount;
    private List<DataPoint> monthlyEarningTrend;
    private List<LoanDTO> recentFundedLoans;
}
