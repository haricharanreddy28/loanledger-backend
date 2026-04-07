package com.loanSystem.mapper;
import com.loanSystem.dto.TransactionDTO;
import com.loanSystem.entity.Transaction;
import org.springframework.stereotype.Component;
@Component
public class TransactionMapper {
    public TransactionDTO toDTO(Transaction transaction) {
        if (transaction == null) return null;
        return TransactionDTO.builder()
                .id(transaction.getId())
                .loanId(transaction.getLoan() != null ? transaction.getLoan().getId() : null)
                .paymentId(transaction.getPayment() != null ? transaction.getPayment().getId() : null)
                .senderId(transaction.getSender() != null ? transaction.getSender().getId() : null)
                .senderName(transaction.getSender() != null ? transaction.getSender().getName() : null)
                .receiverId(transaction.getReceiver() != null ? transaction.getReceiver().getId() : null)
                .receiverName(transaction.getReceiver() != null ? transaction.getReceiver().getName() : null)
                .amount(transaction.getAmount())
                .transactionType(transaction.getTransactionType())
                .description(transaction.getDescription())
                .transactionDate(transaction.getTransactionDate())
                .build();
    }
}
