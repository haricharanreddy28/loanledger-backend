package com.loanSystem.mapper;
import com.loanSystem.dto.PaymentDTO;
import com.loanSystem.entity.Payment;
import org.springframework.stereotype.Component;
@Component
public class PaymentMapper {
    public PaymentDTO toDTO(Payment payment) {
        if (payment == null) return null;
        return PaymentDTO.builder()
                .id(payment.getId())
                .loanId(payment.getLoan() != null ? payment.getLoan().getId() : null)
                .borrowerId(payment.getBorrower() != null ? payment.getBorrower().getId() : null)
                .borrowerName(payment.getBorrower() != null ? payment.getBorrower().getName() : null)
                .emiAmount(payment.getEmiAmount())
                .paidAmount(payment.getPaidAmount())
                .dueDate(payment.getDueDate())
                .paidDate(payment.getPaidDate())
                .status(payment.getStatus())
                .emiNumber(payment.getEmiNumber())
                .build();
    }
}
