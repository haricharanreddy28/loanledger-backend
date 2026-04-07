package com.loanSystem.repository;

import com.loanSystem.entity.Loan;
import com.loanSystem.entity.Payment;
import com.loanSystem.entity.User;
import com.loanSystem.enums.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {
    List<Payment> findByLoan(Loan loan);
    List<Payment> findByBorrower(User borrower);
    List<Payment> findByLoanAndStatus(Loan loan, PaymentStatus status);
    List<Payment> findByBorrowerAndStatus(User borrower, PaymentStatus status);
    List<Payment> findByLoanId(Long loanId);
    List<Payment> findByStatusAndDueDate(PaymentStatus status, java.time.LocalDate dueDate);
    List<Payment> findByStatusAndDueDateBefore(PaymentStatus status, java.time.LocalDate date);
}
