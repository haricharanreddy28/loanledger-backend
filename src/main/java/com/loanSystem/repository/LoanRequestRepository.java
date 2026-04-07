package com.loanSystem.repository;

import com.loanSystem.entity.Loan;
import com.loanSystem.entity.LoanRequest;
import com.loanSystem.entity.User;
import com.loanSystem.enums.LoanRequestStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
@Repository
public interface LoanRequestRepository extends JpaRepository<LoanRequest, Long> {
    List<LoanRequest> findByBorrower(User borrower);
    List<LoanRequest> findByLender(User lender);
    List<LoanRequest> findByStatus(LoanRequestStatus status);
    List<LoanRequest> findByBorrowerAndStatus(User borrower, LoanRequestStatus status);
    List<LoanRequest> findByLoan(Loan loan);
}
