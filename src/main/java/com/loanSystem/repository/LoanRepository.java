package com.loanSystem.repository;
import com.loanSystem.entity.Loan;
import com.loanSystem.entity.User;
import com.loanSystem.enums.LoanStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
@Repository
public interface LoanRepository extends JpaRepository<Loan, Long> {
    List<Loan> findByBorrower(User borrower);
    List<Loan> findByLender(User lender);
    List<Loan> findByStatus(LoanStatus status);
    List<Loan> findByStatusIn(List<LoanStatus> statuses);
    List<Loan> findByBorrowerAndStatus(User borrower, LoanStatus status);
    List<Loan> findByLenderAndStatus(User lender, LoanStatus status);
    List<Loan> findByLenderIsNull();
    List<Loan> findByBorrowerIsNull();
    long countByStatus(LoanStatus status);
    long countByStatusIn(java.util.List<LoanStatus> statuses);
}
