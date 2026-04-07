package com.loanSystem.dto;

import lombok.*;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RiskAnalysisDTO {
    private Map<String, Long> riskLevelDistribution;
    private double averageRiskLevel;
    private long highRiskCount;
    private long approvedHighRiskCount;
    private long rejectedLowRiskCount;
    private Map<String, Long> eligibilityDistribution;
}
