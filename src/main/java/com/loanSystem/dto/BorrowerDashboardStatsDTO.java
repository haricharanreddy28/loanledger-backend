package com.loanSystem.dto;

import lombok.*;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BorrowerDashboardStatsDTO {
    private double totalBorrowed;
    private double totalRepaid;
    private double currentOutstandings;
    private int activeLoans;
    private PaymentDTO nextEmi;
    private List<DataPoint> repaymentTrend;
    private List<PaymentDTO> upcomingEmis;
    private List<TransactionDTO> recentPayments;
}
