package com.loanSystem.dto;
import com.loanSystem.enums.EligibilityStatus;
import com.loanSystem.enums.RiskLevel;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class AnalystReportDTO {
    private Long id;
    @NotNull(message = "Loan ID is required")
    private Long loanId;
    private Long analystId;
    private String analystName;
    @NotNull(message = "Risk level is required")
    private RiskLevel riskLevel;
    @NotNull(message = "Eligibility is required")
    private EligibilityStatus eligibility;
    private String comments;
    private LocalDateTime reviewedAt;
}
