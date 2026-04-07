package com.loanSystem.service;

import com.loanSystem.entity.Payment;
import com.loanSystem.enums.PaymentStatus;
import com.loanSystem.enums.Role;
import com.loanSystem.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class EMIReminderScheduler {

    private final PaymentRepository paymentRepository;
    private final NotificationService notificationService;

    /**
     * Daily EMI Reminder Job — Runs at 9 AM every day.
     */
    @Scheduled(cron = "0 0 9 * * *")
    @Transactional
    public void sendEmiReminders() {
        log.info("Starting EMI Reminder Scheduler job...");

        LocalDate today = LocalDate.now();
        LocalDate tomorrow = today.plusDays(1);

        // 1. Due Tomorrow
        List<Payment> dueTomorrow = paymentRepository.findByStatusAndDueDate(PaymentStatus.PENDING, tomorrow);
        for (Payment payment : dueTomorrow) {
            notificationService.createNotification(
                payment.getBorrower().getId(),
                Role.BORROWER,
                "⏰ Reminder: Your EMI of ₹" + payment.getEmiAmount() + " for Loan #" + payment.getLoan().getId() + " is due tomorrow (" + tomorrow + ")."
            );
        }
        log.info("Sent {} due-tomorrow reminders to borrowers.", dueTomorrow.size());

        // 2. Overdue (Due before today and still PENDING)
        List<Payment> overdue = paymentRepository.findByStatusAndDueDateBefore(PaymentStatus.PENDING, today);
        for (Payment payment : overdue) {
            // Notify Borrower
            notificationService.createNotification(
                payment.getBorrower().getId(),
                Role.BORROWER,
                "⚠️ Overdue Alert: Your EMI of ₹" + payment.getEmiAmount() + " for Loan #" + payment.getLoan().getId() + " was due on " + payment.getDueDate() + ". Please pay immediately to avoid penalties."
            );

            // Notify Lender
            if (payment.getLoan().getLender() != null) {
                notificationService.createNotification(
                    payment.getLoan().getLender().getId(),
                    Role.LENDER,
                    "❗ Alert: Borrower " + payment.getBorrower().getName() + " has missed the EMI payment of ₹" + payment.getEmiAmount() + " for Loan #" + payment.getLoan().getId() + " (Due: " + payment.getDueDate() + ")."
                );
            }
        }
        log.info("Sent overdue alerts for {} payments.", overdue.size());

        log.info("EMI Reminder Scheduler job completed.");
    }
}
