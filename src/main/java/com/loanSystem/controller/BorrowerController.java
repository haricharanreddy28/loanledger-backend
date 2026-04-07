package com.loanSystem.controller;

import com.loanSystem.dto.*;
import com.loanSystem.service.BorrowerService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/borrower")
@RequiredArgsConstructor
@CrossOrigin(originPatterns = "*")
public class BorrowerController {

    private final BorrowerService borrowerService;

    @PostMapping("/loans/apply-custom")
    public ResponseEntity<ApiResponse<LoanDTO>> applyCustomLoan(
            @Valid @RequestBody LoanDTO loanDTO,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        LoanDTO result = borrowerService.applyCustomLoan(loanDTO, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success("Custom loan application submitted successfully", result));
    }

    @PostMapping("/loans/apply-preoffered")
    public ResponseEntity<ApiResponse<LoanRequestDTO>> applyForPreOfferedLoan(
            @Valid @RequestBody LoanRequestDTO requestDTO,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        LoanRequestDTO result = borrowerService.applyForPreOfferedLoan(requestDTO, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success("Pre-offered loan application accepted", result));
    }

    @GetMapping("/my-loans")
    public ResponseEntity<ApiResponse<List<LoanDTO>>> getMyLoans(@AuthenticationPrincipal UserDetails userDetails) {
        List<LoanDTO> loans = borrowerService.getMyLoans(userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success("Loans retrieved successfully", loans));
    }

    @GetMapping("/my-payments")
    public ResponseEntity<ApiResponse<List<PaymentDTO>>> getMyPayments(@AuthenticationPrincipal UserDetails userDetails) {
        List<PaymentDTO> payments = borrowerService.getMyPayments(userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success("Payments retrieved successfully", payments));
    }

    @GetMapping("/loans/{loanId}/emi-schedule")
    public ResponseEntity<ApiResponse<List<PaymentDTO>>> getEmiSchedule(
            @PathVariable Long loanId,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        List<PaymentDTO> schedule = borrowerService.getEmiSchedule(loanId, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success("EMI schedule retrieved successfully", schedule));
    }

    @PostMapping("/payments/{paymentId}/pay")
    public ResponseEntity<ApiResponse<PaymentDTO>> makePayment(
            @PathVariable Long paymentId,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        PaymentDTO payment = borrowerService.makePayment(paymentId, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success("EMI payment processed successfully", payment));
    }

    /**
     * POST /api/borrower/pay/{loanId}
     * Pays the next pending EMI for the given loan automatically.
     */
    @PostMapping("/pay/{loanId}")
    public ResponseEntity<ApiResponse<PaymentDTO>> makePaymentByLoan(
            @PathVariable Long loanId,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        PaymentDTO payment = borrowerService.makePaymentByLoan(loanId, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success("Next EMI payment processed successfully", payment));
    }

    @GetMapping("/my-transactions")
    public ResponseEntity<ApiResponse<List<TransactionDTO>>> getMyTransactions(@AuthenticationPrincipal UserDetails userDetails) {
        List<TransactionDTO> txns = borrowerService.getMyTransactions(userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success("Transactions retrieved successfully", txns));
    }

    @GetMapping("/available-loan-offers")
    public ResponseEntity<ApiResponse<List<LoanDTO>>> getAvailableLoanOffers() {
        List<LoanDTO> offers = borrowerService.getAvailableLoanOffers();
        return ResponseEntity.ok(ApiResponse.success("Available loan offers retrieved successfully", offers));
    }

    @GetMapping("/stats")
    public ResponseEntity<ApiResponse<BorrowerDashboardStatsDTO>> getBorrowerStats(@AuthenticationPrincipal UserDetails userDetails) {
        BorrowerDashboardStatsDTO stats = borrowerService.getBorrowerStats(userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success("Borrower dashboard stats retrieved successfully", stats));
    }
}