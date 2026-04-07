package com.loanSystem.controller;

import com.loanSystem.dto.*;
import com.loanSystem.service.AdminService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@CrossOrigin(originPatterns = "*")
public class AdminController {

    private final AdminService adminService;

    @GetMapping("/pending-users")
    public ResponseEntity<ApiResponse<List<UserDTO>>> getPendingUsers() {
        List<UserDTO> users = adminService.getPendingUsers();
        return ResponseEntity.ok(ApiResponse.success("Pending users retrieved successfully", users));
    }

    @PutMapping("/approve/{id}")
    public ResponseEntity<ApiResponse<UserDTO>> approveUser(@PathVariable Long id) {
        UserDTO user = adminService.approveUser(id);
        return ResponseEntity.ok(ApiResponse.success("User approved successfully", user));
    }

    @PatchMapping("/users/{id}/flag")
    public ResponseEntity<ApiResponse<UserDTO>> toggleFlag(@PathVariable Long id) {
        UserDTO user = adminService.toggleFlag(id);
        return ResponseEntity.ok(ApiResponse.success("User flag status toggled successfully", user));
    }

    @GetMapping("/loans/status/{status}")
    public ResponseEntity<ApiResponse<List<LoanDTO>>> getLoansByStatus(@PathVariable String status) {
        List<LoanDTO> loans = adminService.getLoansByStatus(status);
        return ResponseEntity.ok(ApiResponse.success("Loans with status " + status + " retrieved successfully", loans));
    }

    @GetMapping("/payments/loan/{loanId}")
    public ResponseEntity<ApiResponse<List<PaymentDTO>>> getPaymentsByLoan(@PathVariable Long loanId) {
        List<PaymentDTO> payments = adminService.getPaymentsByLoan(loanId);
        return ResponseEntity.ok(ApiResponse.success("Payments for loan #" + loanId + " retrieved successfully", payments));
    }

    @GetMapping("/users")
    public ResponseEntity<ApiResponse<List<UserDTO>>> getAllUsers() {
        List<UserDTO> users = adminService.getAllUsers();
        return ResponseEntity.ok(ApiResponse.success("All users retrieved successfully", users));
    }

    @GetMapping("/users/{id}")
    public ResponseEntity<ApiResponse<UserDTO>> getUserById(@PathVariable Long id) {
        UserDTO user = adminService.getUserById(id);
        return ResponseEntity.ok(ApiResponse.success("User retrieved successfully", user));
    }

    @GetMapping("/users/role/{role}")
    public ResponseEntity<ApiResponse<List<UserDTO>>> getUsersByRole(@PathVariable String role) {
        List<UserDTO> users = adminService.getUsersByRole(role);
        return ResponseEntity.ok(ApiResponse.success("Users with role " + role + " retrieved successfully", users));
    }

    @PostMapping("/users")
    public ResponseEntity<ApiResponse<UserDTO>> createUser(@Valid @RequestBody RegisterRequest request) {
        UserDTO user = adminService.createUser(request);
        return ResponseEntity.ok(ApiResponse.success("User created successfully", user));
    }

    @PutMapping("/users/{id}")
    public ResponseEntity<ApiResponse<UserDTO>> updateUser(@PathVariable Long id, @Valid @RequestBody UserDTO userDTO) {
        UserDTO user = adminService.updateUser(id, userDTO);
        return ResponseEntity.ok(ApiResponse.success("User updated successfully", user));
    }

    @DeleteMapping("/users/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteUser(@PathVariable Long id) {
        adminService.deleteUser(id);
        return ResponseEntity.ok(ApiResponse.success("User deleted successfully", null));
    }

    @PatchMapping("/users/{id}/status")
    public ResponseEntity<ApiResponse<UserDTO>> toggleUserStatus(@PathVariable Long id) {
        UserDTO user = adminService.toggleUserStatus(id);
        return ResponseEntity.ok(ApiResponse.success("User status toggled successfully", user));
    }

    @GetMapping("/loans")
    public ResponseEntity<ApiResponse<List<LoanDTO>>> getAllLoans() {
        List<LoanDTO> loans = adminService.getAllLoans();
        return ResponseEntity.ok(ApiResponse.success("All loans retrieved successfully", loans));
    }

    @GetMapping("/payments")
    public ResponseEntity<ApiResponse<List<PaymentDTO>>> getAllPayments() {
        List<PaymentDTO> payments = adminService.getAllPayments();
        return ResponseEntity.ok(ApiResponse.success("All payments retrieved successfully", payments));
    }

    @GetMapping("/transactions")
    public ResponseEntity<ApiResponse<List<TransactionDTO>>> getAllTransactions() {
        List<TransactionDTO> txns = adminService.getAllTransactions();
        return ResponseEntity.ok(ApiResponse.success("All transactions retrieved successfully", txns));
    }

    @GetMapping("/stats")
    public ResponseEntity<ApiResponse<AdminDashboardStatsDTO>> getAdminStats() {
        AdminDashboardStatsDTO stats = adminService.getAdminStats();
        return ResponseEntity.ok(ApiResponse.success("Admin dashboard stats retrieved successfully", stats));
    }
}