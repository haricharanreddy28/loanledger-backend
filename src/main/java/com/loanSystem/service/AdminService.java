package com.loanSystem.service;

import com.loanSystem.dto.*;
import com.loanSystem.entity.User;
import com.loanSystem.enums.Role;
import com.loanSystem.enums.UserStatus;
import com.loanSystem.exception.ResourceNotFoundException;
import com.loanSystem.mapper.*;
import com.loanSystem.repository.*;
import com.loanSystem.security.AuditAction;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AdminService {

    private final UserRepository userRepository;
    private final LoanRepository loanRepository;
    private final PaymentRepository paymentRepository;
    private final TransactionRepository transactionRepository;
    private final UserMapper userMapper;
    private final LoanMapper loanMapper;
    private final PaymentMapper paymentMapper;
    private final TransactionMapper transactionMapper;
    private final PasswordEncoder passwordEncoder;

    public List<UserDTO> getPendingUsers() {
        return userRepository.findByApprovedFalse()
                .stream()
                .map(userMapper::toDTO)
                .collect(Collectors.toList());
    }

    @AuditAction("Approve User")
    public UserDTO approveUser(@NonNull Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", id));
        user.setApproved(true);
        userRepository.save(user);
        log.info("User {} ({}) approved by admin", user.getName(), user.getEmail());
        return userMapper.toDTO(user);
    }

    @AuditAction("Toggle User Flag")
    public UserDTO toggleFlag(@NonNull Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", id));
        user.setFlagged(!user.isFlagged());
        userRepository.save(user);
        log.info("User {} flag status updated to: {}", user.getEmail(), user.isFlagged());
        return userMapper.toDTO(user);
    }

    public List<LoanDTO> getLoansByStatus(String status) {
        com.loanSystem.enums.LoanStatus statusEnum = com.loanSystem.enums.LoanStatus.valueOf(status.toUpperCase());
        return loanRepository.findByStatus(statusEnum)
                .stream()
                .map(loanMapper::toDTO)
                .collect(Collectors.toList());
    }

    public List<PaymentDTO> getPaymentsByLoan(Long loanId) {
        return paymentRepository.findByLoanId(loanId)
                .stream()
                .map(paymentMapper::toDTO)
                .collect(Collectors.toList());
    }

    public List<UserDTO> getAllUsers() {
        return userRepository.findAll()
                .stream()
                .map(userMapper::toDTO)
                .collect(Collectors.toList());
    }

    public UserDTO getUserById(@NonNull Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", id));
        return userMapper.toDTO(user);
    }

    public List<UserDTO> getUsersByRole(String role) {
        Role roleEnum = Role.valueOf(role.toUpperCase());
        return userRepository.findByRole(roleEnum)
                .stream()
                .map(userMapper::toDTO)
                .collect(Collectors.toList());
    }

    @AuditAction("Create User (Admin)")
    public UserDTO createUser(@NonNull RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new IllegalStateException("Email already exists: " + request.getEmail());
        }
        User user = User.builder()
                .name(request.getName())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .role(request.getRole())
                .status(UserStatus.ACTIVE)
                .approved(true)
                .build();
        User savedUser = userRepository.save(user);
        return userMapper.toDTO(savedUser);
    }

    @AuditAction("Update User (Admin)")
    public UserDTO updateUser(@NonNull Long id, @NonNull UserDTO userDTO) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", id));
        user.setName(userDTO.getName());
        user.setRole(userDTO.getRole());
        User saved = userRepository.save(user);
        return userMapper.toDTO(saved);
    }

    @AuditAction("Delete User (Admin)")
    public void deleteUser(@NonNull Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", id));
        userRepository.delete(user);
    }

    @AuditAction("Toggle User Status (Block/Active)")
    public UserDTO toggleUserStatus(@NonNull Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", id));
        if (user.getStatus() == UserStatus.ACTIVE) {
            user.setStatus(UserStatus.BLOCKED);
        } else {
            user.setStatus(UserStatus.ACTIVE);
        }
        userRepository.save(user);
        return userMapper.toDTO(user);
    }

    public List<LoanDTO> getAllLoans() {
        return loanRepository.findAll()
                .stream()
                .map(loanMapper::toDTO)
                .collect(Collectors.toList());
    }

    public List<PaymentDTO> getAllPayments() {
        return paymentRepository.findAll()
                .stream()
                .map(paymentMapper::toDTO)
                .collect(Collectors.toList());
    }

    public List<TransactionDTO> getAllTransactions() {
        return transactionRepository.findAll()
                .stream()
                .map(transactionMapper::toDTO)
                .collect(Collectors.toList());
    }

    public AdminDashboardStatsDTO getAdminStats() {
        long totalUsers = userRepository.count();
        long totalActiveLoans = loanRepository.countByStatus(com.loanSystem.enums.LoanStatus.ACTIVE);
        long pendingUserApprovals = userRepository.findByApprovedFalse().size();
        long pendingLoanReviews = loanRepository.findByStatus(com.loanSystem.enums.LoanStatus.PENDING_ANALYST).size();
        
        double totalDisbursed = transactionRepository.findAll().stream()
                .filter(t -> "LOAN_DISBURSEMENT".equals(t.getTransactionType()))
                .mapToDouble(com.loanSystem.entity.Transaction::getAmount)
                .sum();
                
        double totalRepaid = transactionRepository.findAll().stream()
                .filter(t -> "EMI_PAYMENT".equals(t.getTransactionType()))
                .mapToDouble(com.loanSystem.entity.Transaction::getAmount)
                .sum();

        Map<String, Long> statusDistribution = loanRepository.findAll().stream()
                .collect(Collectors.groupingBy(l -> l.getStatus().name(), Collectors.counting()));

        List<TransactionDTO> recentTransactions = transactionRepository.findAll().stream()
                .sorted((a, b) -> b.getId().compareTo(a.getId()))
                .limit(10)
                .map(transactionMapper::toDTO)
                .collect(Collectors.toList());

        return AdminDashboardStatsDTO.builder()
                .totalUsers(totalUsers)
                .totalActiveLoans(totalActiveLoans)
                .pendingUserApprovals(pendingUserApprovals)
                .pendingLoanReviews(pendingLoanReviews)
                .totalDisbursedAmount(totalDisbursed)
                .totalRepaidAmount(totalRepaid)
                .loanStatusDistribution(statusDistribution)
                .recentTransactions(recentTransactions)
                .userRegistrationTrend(java.util.Collections.emptyList()) // Placeholder
                .build();
    }
}
