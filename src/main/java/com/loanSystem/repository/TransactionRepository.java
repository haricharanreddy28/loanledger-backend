package com.loanSystem.repository;
import com.loanSystem.entity.Loan;
import com.loanSystem.entity.Transaction;
import com.loanSystem.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
@Repository
public interface TransactionRepository extends JpaRepository<Transaction, Long> {
    List<Transaction> findByLoan(Loan loan);
    List<Transaction> findBySender(User sender);
    List<Transaction> findByReceiver(User receiver);
    List<Transaction> findBySenderOrReceiver(User sender, User receiver);
}
