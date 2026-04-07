package com.loanSystem.controller;

import com.loanSystem.dto.*;
import com.loanSystem.service.AnalystService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/analyst")
@RequiredArgsConstructor
@CrossOrigin(originPatterns = "*")
@PreAuthorize("hasAnyRole('ANALYST', 'ADMIN')")
public class AnalystController {

    private final AnalystService analystService;

    @GetMapping("/pending-reviews")
    @PreAuthorize("hasAnyRole('ANALYST', 'ADMIN')")
    public ResponseEntity<ApiResponse<List<LoanDTO>>> getLoansForReview() {
        List<LoanDTO> loans = analystService.getLoansForReview();
        return ResponseEntity.ok(ApiResponse.success("Pending reviews retrieved successfully", loans));
    }

    @PostMapping("/submit-report")
    @PreAuthorize("hasRole('ADMIN')") // Analyst is read-only per requirements
    public ResponseEntity<ApiResponse<AnalystReportDTO>> submitReport(
            @Valid @RequestBody AnalystReportDTO reportDTO,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        AnalystReportDTO result = analystService.submitReport(reportDTO, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success("Analyst report submitted successfully", result));
    }

    @GetMapping("/my-reports")
    public ResponseEntity<ApiResponse<List<AnalystReportDTO>>> getMyReports(@AuthenticationPrincipal UserDetails userDetails) {
        List<AnalystReportDTO> reports = analystService.getMyReports(userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success("Your reports retrieved successfully", reports));
    }

    @GetMapping("/reports/loan/{loanId}")
    public ResponseEntity<ApiResponse<AnalystReportDTO>> getReportByLoan(@PathVariable Long loanId) {
        AnalystReportDTO report = analystService.getReportByLoan(loanId);
        return ResponseEntity.ok(ApiResponse.success("Report for loan retrieved successfully", report));
    }

    @GetMapping("/borrowers")
    public ResponseEntity<ApiResponse<List<UserDTO>>> getAllBorrowers() {
        List<UserDTO> borrowers = analystService.getAllBorrowers();
        return ResponseEntity.ok(ApiResponse.success("Borrowers retrieved successfully", borrowers));
    }

    @GetMapping("/lenders")
    public ResponseEntity<ApiResponse<List<UserDTO>>> getAllLenders() {
        List<UserDTO> lenders = analystService.getAllLenders();
        return ResponseEntity.ok(ApiResponse.success("Lenders retrieved successfully", lenders));
    }

    @GetMapping("/loan-summary")
    public ResponseEntity<ApiResponse<AnalystDashboardStatsDTO>> getAnalystStats() {
        AnalystDashboardStatsDTO stats = analystService.getLoanSummary();
        return ResponseEntity.ok(ApiResponse.success("Analytics fetched", stats));
    }

    @GetMapping("/risk-analysis")
    public ResponseEntity<ApiResponse<RiskAnalysisDTO>> getRiskAnalysis() {
        RiskAnalysisDTO risk = analystService.getRiskAnalysis();
        return ResponseEntity.ok(ApiResponse.success("Analytics fetched", risk));
    }

    @GetMapping("/repayment-trends")
    public ResponseEntity<ApiResponse<RepaymentTrendDTO>> getRepaymentTrends() {
        RepaymentTrendDTO trends = analystService.getRepaymentTrends();
        return ResponseEntity.ok(ApiResponse.success("Analytics fetched", trends));
    }

    @GetMapping("/analytics/user-activity")
    public ResponseEntity<ApiResponse<List<DataPoint>>> getUserActivityInsights() {
        List<DataPoint> insights = analystService.getUserActivityInsights();
        return ResponseEntity.ok(ApiResponse.success("Analytics fetched", insights));
    }
}