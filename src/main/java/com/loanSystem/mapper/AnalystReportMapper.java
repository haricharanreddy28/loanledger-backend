package com.loanSystem.mapper;
import com.loanSystem.dto.AnalystReportDTO;
import com.loanSystem.entity.AnalystReport;
import org.springframework.stereotype.Component;
@Component
public class AnalystReportMapper {
    public AnalystReportDTO toDTO(AnalystReport report) {
        if (report == null) return null;
        return AnalystReportDTO.builder()
                .id(report.getId())
                .loanId(report.getLoan() != null ? report.getLoan().getId() : null)
                .analystId(report.getAnalyst() != null ? report.getAnalyst().getId() : null)
                .analystName(report.getAnalyst() != null ? report.getAnalyst().getName() : null)
                .riskLevel(report.getRiskLevel())
                .eligibility(report.getEligibility())
                .comments(report.getComments())
                .reviewedAt(report.getReviewedAt())
                .build();
    }
}
