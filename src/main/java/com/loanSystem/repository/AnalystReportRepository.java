package com.loanSystem.repository;
import com.loanSystem.entity.AnalystReport;
import com.loanSystem.entity.Loan;
import com.loanSystem.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;
@Repository
public interface AnalystReportRepository extends JpaRepository<AnalystReport, Long> {
    Optional<AnalystReport> findByLoan(Loan loan);
    List<AnalystReport> findByAnalyst(User analyst);
    boolean existsByLoan(Loan loan);
    long countByRiskLevel(com.loanSystem.enums.RiskLevel riskLevel);
    long countByEligibility(com.loanSystem.enums.EligibilityStatus eligibility);
    long countByReviewedAtAfter(java.time.LocalDateTime date);
    
    @org.springframework.data.jpa.repository.Query("SELECT AVG(CASE WHEN r.riskLevel = 'LOW' THEN 1 WHEN r.riskLevel = 'MEDIUM' THEN 2 WHEN r.riskLevel = 'HIGH' THEN 3 ELSE 0 END) FROM AnalystReport r")
    Double findAverageRiskScore();
}
