package com.loanSystem.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "transactions", indexes = {
    @Index(name = "idx_transactions_type_date", columnList = "transactionType, transactionDate")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Transaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "loan_id", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Loan loan;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "payment_id")
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Payment payment;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sender_id", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private User sender;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "receiver_id", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private User receiver;

    @Column(nullable = false)
    private Double amount;

    @Column(nullable = false, length = 64)
    private String transactionType;

    @Column(length = 255)
    private String description;

    @org.hibernate.annotations.CreationTimestamp
    @Column(name = "transaction_date", updatable = false)
    private java.time.LocalDateTime transactionDate;

    @org.hibernate.annotations.UpdateTimestamp
    @Column(name = "updated_at")
    private java.time.LocalDateTime updatedAt;
}
