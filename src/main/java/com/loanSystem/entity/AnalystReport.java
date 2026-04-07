package com.loanSystem.entity;

import com.loanSystem.enums.EligibilityStatus;
import com.loanSystem.enums.RiskLevel;
import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "analyst_reports", indexes = {
    @Index(name = "idx_analyst_reports_risk_elig", columnList = "riskLevel, eligibility")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AnalystReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "loan_id", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Loan loan;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "analyst_id", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private User analyst;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private RiskLevel riskLevel;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private EligibilityStatus eligibility;

    @Column(columnDefinition = "TEXT")
    private String comments;

    @org.hibernate.annotations.CreationTimestamp
    @Column(name = "reviewed_at", updatable = false)
    private LocalDateTime reviewedAt;

    @org.hibernate.annotations.UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
