package com.loanSystem.dto;

import lombok.*;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RepaymentTrendDTO {
    private List<DataPoint> monthlyRepayments;
    private long totalOnTimePayments;
    private long totalLatePayments;
    private double repaymentVelocity;
    private double projectedNextMonthRepayment;
}
