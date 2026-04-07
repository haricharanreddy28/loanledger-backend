package com.loanSystem.dto;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class TransactionDTO {
    private Long id;
    private Long loanId;
    private Long paymentId;
    private Long senderId;
    private String senderName;
    private Long receiverId;
    private String receiverName;
    private Double amount;
    private String transactionType;
    private String description;
    private LocalDateTime transactionDate;
}
