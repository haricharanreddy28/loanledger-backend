package com.loanSystem.service;

import com.loanSystem.dto.RazorpayOrderRequest;
import com.loanSystem.dto.RazorpayOrderResponse;
import com.loanSystem.dto.RazorpayPaymentVerificationRequest;
import com.loanSystem.entity.Loan;
import com.loanSystem.entity.Payment;
import com.loanSystem.entity.Transaction;
import com.loanSystem.entity.User;
import com.loanSystem.enums.PaymentStatus;
import com.loanSystem.exception.ResourceNotFoundException;
import com.loanSystem.repository.PaymentRepository;
import com.loanSystem.repository.TransactionRepository;
import com.razorpay.Order;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Date;

@Slf4j
@Service
@RequiredArgsConstructor
public class RazorpayService {

    private final RazorpayClient razorpayClient;
    private final PaymentRepository paymentRepository;
    private final TransactionRepository transactionRepository;
    private final NotificationService notificationService;
    private final EmailService emailService;

    @Value("${razorpay.key.secret}")
    private String razorpayKeySecret;

    public RazorpayOrderResponse createOrder(RazorpayOrderRequest request) throws RazorpayException {
        log.info("Creating Razorpay order for amount: {} INR", request.getAmount());

        Payment payment = paymentRepository.findById(request.getPaymentId())
                .orElseThrow(() -> new ResourceNotFoundException("Payment", "id", request.getPaymentId()));

        JSONObject orderRequest = new JSONObject();
        orderRequest.put("amount", Math.round(request.getAmount() * 100));
        orderRequest.put("currency", request.getCurrency());
        orderRequest.put("receipt", request.getReceipt());
        orderRequest.put("payment_capture", 1);

        Order order = razorpayClient.orders.create(orderRequest);

        payment.setRazorpayOrderId(order.get("id"));
        paymentRepository.save(payment);

        RazorpayOrderResponse response = new RazorpayOrderResponse();
        response.setId(order.get("id"));
        response.setEntity(order.get("entity"));
        response.setAmount(((Number) order.get("amount")).doubleValue());
        response.setAmountPaid(order.get("amount_paid").toString());
        response.setAmountDue(order.get("amount_due").toString());
        response.setCurrency(order.get("currency"));
        response.setReceipt(order.get("receipt"));
        response.setStatus(order.get("status"));
        response.setAttempts(((Number) order.get("attempts")).longValue());
        Object createdAt = order.get("created_at");
        if (createdAt instanceof Number number) {
            response.setCreatedAt(number.longValue());
        } else if (createdAt instanceof Date date) {
            response.setCreatedAt(date.getTime() / 1000);
        }

        log.info("Razorpay order created successfully: {}", response.getId());
        return response;
    }

    @Transactional
    public boolean verifyAndProcessPayment(RazorpayPaymentVerificationRequest request) {
        try {
            boolean isValid = verifyPaymentSignature(
                    request.getRazorpayOrderId(),
                    request.getRazorpayPaymentId(),
                    request.getRazorpaySignature()
            );

            if (!isValid) {
                log.error("Invalid Razorpay payment signature for order: {}", request.getRazorpayOrderId());
                return false;
            }

            Payment payment = paymentRepository.findById(request.getPaymentId())
                    .orElseThrow(() -> new ResourceNotFoundException("Payment", "id", request.getPaymentId()));

            payment.setStatus(PaymentStatus.PAID);
            payment.setPaidDate(LocalDate.now());
            payment.setPaidAmount(payment.getEmiAmount());
            payment.setRazorpayPaymentId(request.getRazorpayPaymentId());
            payment.setRazorpaySignature(request.getRazorpaySignature());
            paymentRepository.save(payment);

            Loan loan = payment.getLoan();
            User borrower = payment.getBorrower();
            User lender = loan.getLender();

            Transaction transaction = Transaction.builder()
                    .loan(loan)
                    .payment(payment)
                    .sender(borrower)
                    .receiver(lender)
                    .amount(payment.getEmiAmount())
                    .transactionType("EMI_PAYMENT")
                    .transactionDate(LocalDateTime.now())
                    .description("EMI payment sent via Razorpay")
                    .build();

            transactionRepository.save(transaction);

            log.info("Sending payment notification emails to borrower: {} and lender: {}", borrower.getEmail(), lender.getEmail());
            sendPaymentReceiptToBorrower(borrower, payment, lender);
            sendPaymentReceiptToLender(lender, payment, borrower);

            notificationService.createNotification(
                    lender.getId(),
                    lender.getRole(),
                    String.format("You have received payment of Rs. %.2f for EMI due on %s",
                            payment.getEmiAmount(), payment.getDueDate())
            );

            notificationService.createNotification(
                    borrower.getId(),
                    borrower.getRole(),
                    String.format("You have successfully sent payment of Rs. %.2f for EMI due on %s",
                            payment.getEmiAmount(), payment.getDueDate())
            );

            log.info("Payment processed successfully for payment ID: {}", request.getPaymentId());
            return true;
        } catch (Exception e) {
            log.error("Error processing Razorpay payment: {}", e.getMessage(), e);
            return false;
        }
    }

    private boolean verifyPaymentSignature(String orderId, String paymentId, String signature) {
        try {
            String data = orderId + "|" + paymentId;
            Mac mac = Mac.getInstance("HmacSHA256");
            SecretKeySpec secretKey = new SecretKeySpec(razorpayKeySecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
            mac.init(secretKey);

            byte[] hash = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            StringBuilder expectedSignature = new StringBuilder();
            for (byte b : hash) {
                expectedSignature.append(String.format("%02x", b));
            }
            return expectedSignature.toString().equals(signature);
        } catch (NoSuchAlgorithmException | InvalidKeyException e) {
            log.error("Error verifying payment signature: {}", e.getMessage(), e);
            return false;
        }
    }

    private void sendPaymentReceiptToBorrower(User borrower, Payment payment, User lender) {
        try {
            String subject = "Payment Sent Successfully - Loan EMI";
            String body = String.format(
                    "Dear %s,\n\n" +
                            "Your EMI payment has been processed successfully.\n\n" +
                            "Payment Details:\n" +
                            "- Amount: Rs. %.2f\n" +
                            "- Due Date: %s\n" +
                            "- Payment Date: %s\n" +
                            "- Lender: %s\n" +
                            "- Loan ID: %d\n\n" +
                            "Thank you for using Loan Ledger.\n",
                    borrower.getName(),
                    payment.getEmiAmount(),
                    payment.getDueDate(),
                    payment.getPaidDate(),
                    lender.getName(),
                    payment.getLoan().getId()
            );
            emailService.sendEmail(borrower.getEmail(), subject, body);
        } catch (Exception e) {
            log.error("Failed to send borrower payment email: {}", e.getMessage(), e);
        }
    }

    private void sendPaymentReceiptToLender(User lender, Payment payment, User borrower) {
        try {
            String subject = "Payment Received - Loan EMI";
            String body = String.format(
                    "Dear %s,\n\n" +
                            "You have received an EMI payment.\n\n" +
                            "Payment Details:\n" +
                            "- Amount: Rs. %.2f\n" +
                            "- Due Date: %s\n" +
                            "- Payment Date: %s\n" +
                            "- Borrower: %s\n" +
                            "- Loan ID: %d\n" +
                            "- Razorpay Payment ID: %s\n\n" +
                            "Thank you for using Loan Ledger.\n",
                    lender.getName(),
                    payment.getEmiAmount(),
                    payment.getDueDate(),
                    payment.getPaidDate(),
                    borrower.getName(),
                    payment.getLoan().getId(),
                    payment.getRazorpayPaymentId() != null ? payment.getRazorpayPaymentId() : "N/A"
            );
            emailService.sendEmail(lender.getEmail(), subject, body);
        } catch (Exception e) {
            log.error("Failed to send lender payment email: {}", e.getMessage(), e);
        }
    }
}
