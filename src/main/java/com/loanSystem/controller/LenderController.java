package com.loanSystem.controller;

import com.loanSystem.dto.*;
import com.loanSystem.service.LenderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/lender")
@RequiredArgsConstructor
@CrossOrigin(originPatterns = "*")
public class LenderController {

    private final LenderService lenderService;

    @PostMapping("/loans/offer")
    public ResponseEntity<ApiResponse<LoanDTO>> createLoanOffer(
            @Valid @RequestBody LoanDTO loanDTO,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        LoanDTO result = lenderService.createLoanOffer(loanDTO, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success("Loan offer created successfully", result));
    }

    @GetMapping("/my-offers")
    public ResponseEntity<ApiResponse<List<LoanDTO>>> getMyLoanOffers(@AuthenticationPrincipal UserDetails userDetails) {
        List<LoanDTO> result = lenderService.getMyLoanOffers(userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success("Loan offers retrieved successfully", result));
    }

    /**
     * GET /api/lender/loans
     * Returns all analyst-approved loans available for lenders to fund.
     */
    @GetMapping("/loans")
    public ResponseEntity<ApiResponse<List<LoanDTO>>> getApprovedLoans(@AuthenticationPrincipal UserDetails userDetails) {
        List<LoanDTO> result = lenderService.getApprovedLoans(userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success("Analyst-approved loans retrieved successfully", result));
    }

    /**
     * GET /api/lender/loans/ready-for-funding
     * Returns ANALYZED loans with no lender assigned yet.
     */
    @GetMapping("/loans/ready-for-funding")
    public ResponseEntity<ApiResponse<List<LoanDTO>>> getLoansReadyForFunding() {
        List<LoanDTO> result = lenderService.getLoansReadyForFunding();
        return ResponseEntity.ok(ApiResponse.success("Loans ready for funding retrieved successfully", result));
    }

    @GetMapping("/borrower-requests")
    public ResponseEntity<ApiResponse<List<LoanRequestDTO>>> getBorrowerRequests(@AuthenticationPrincipal UserDetails userDetails) {
        List<LoanRequestDTO> result = lenderService.getBorrowerRequests(userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success("Borrower requests retrieved successfully", result));
    }

    @PostMapping("/loans/{loanId}/approve")
    public ResponseEntity<ApiResponse<LoanDTO>> approveLoan(
            @PathVariable Long loanId,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        LoanDTO result = lenderService.approveLoan(loanId, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success("Loan approved and funded successfully", result));
    }

    @PostMapping("/loans/{loanId}/reject")
    public ResponseEntity<ApiResponse<LoanDTO>> rejectLoan(
            @PathVariable Long loanId,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        LoanDTO result = lenderService.rejectLoan(loanId, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success("Loan application rejected successfully", result));
    }

    @GetMapping("/loans/{loanId}/repayments")
    public ResponseEntity<ApiResponse<List<PaymentDTO>>> getLoanRepayments(
            @PathVariable Long loanId,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        List<PaymentDTO> result = lenderService.getLoanRepayments(loanId, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success("Loan repayments retrieved successfully", result));
    }

    @GetMapping("/my-transactions")
    public ResponseEntity<ApiResponse<List<TransactionDTO>>> getMyTransactions(@AuthenticationPrincipal UserDetails userDetails) {
        List<TransactionDTO> result = lenderService.getMyTransactions(userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success("Transactions retrieved successfully", result));
    }

    @GetMapping("/stats")
    public ResponseEntity<ApiResponse<LenderDashboardStatsDTO>> getLenderStats(@AuthenticationPrincipal UserDetails userDetails) {
        LenderDashboardStatsDTO result = lenderService.getLenderStats(userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success("Lender dashboard stats retrieved successfully", result));
    }
}