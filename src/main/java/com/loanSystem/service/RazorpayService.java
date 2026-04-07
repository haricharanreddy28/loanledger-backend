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
import com.loanSystem.repository.LoanRepository;
import com.loanSystem.repository.PaymentRepository;
import com.loanSystem.repository.TransactionRepository;
import com.loanSystem.repository.UserRepository;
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
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Base64;

@Slf4j
@Service
@RequiredArgsConstructor
public class RazorpayService {

    private final RazorpayClient razorpayClient;
    private final PaymentRepository paymentRepository;
    private final LoanRepository loanRepository;
    private final TransactionRepository transactionRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final EmailService emailService;

    @Value("${razorpay.key.secret}")
    private String razorpayKeySecret;

    public RazorpayOrderResponse createOrder(RazorpayOrderRequest request) throws RazorpayException {
        log.info("Creating Razorpay order for amount: {} INR", request.getAmount());

        // Update payment with Razorpay order ID
        if (request.getPaymentId() != null) {
            Payment payment = paymentRepository.findById(request.getPaymentId())
                .orElseThrow(() -> new ResourceNotFoundException("Payment", "id", request.getPaymentId()));
            // We'll set the order ID after creating the order
        }

        JSONObject orderRequest = new JSONObject();
        orderRequest.put("amount", (int)(request.getAmount() * 100)); // Amount in paisa
        orderRequest.put("currency", request.getCurrency());
        orderRequest.put("receipt", request.getReceipt());
        orderRequest.put("payment_capture", 1); // Auto capture

        Order order = razorpayClient.orders.create(orderRequest);

        // Update payment with Razorpay order ID
        if (request.getPaymentId() != null) {
            Payment payment = paymentRepository.findById(request.getPaymentId()).orElse(null);
            if (payment != null) {
                payment.setRazorpayOrderId(order.get("id"));
                paymentRepository.save(payment);
            }
        }

        RazorpayOrderResponse response = new RazorpayOrderResponse();
        response.setId(order.get("id"));
        response.setEntity(order.get("entity"));
        response.setAmount((Double) order.get("amount"));
        response.setAmountPaid(order.get("amount_paid").toString());
        response.setAmountDue(order.get("amount_due").toString());
        response.setCurrency(order.get("currency"));
        response.setReceipt(order.get("receipt"));
        response.setStatus(order.get("status"));
        response.setAttempts((Long) order.get("attempts"));
        response.setCreatedAt((Long) order.get("created_at"));

        log.info("Razorpay order created successfully: {}", response.getId());
        return response;
    }

    @Transactional
    public boolean verifyAndProcessPayment(RazorpayPaymentVerificationRequest request) {
        try {
            // Verify payment signature
            boolean isValid = verifyPaymentSignature(
                request.getRazorpayOrderId(),
                request.getRazorpayPaymentId(),
                request.getRazorpaySignature()
            );

            if (!isValid) {
                log.error("Invalid Razorpay payment signature for order: {}", request.getRazorpayOrderId());
                return false;
            }

            // Update payment status
            Payment payment = paymentRepository.findById(request.getPaymentId())
                .orElseThrow(() -> new ResourceNotFoundException("Payment", "id", request.getPaymentId()));

            payment.setStatus(PaymentStatus.PAID);
            payment.setPaidDate(LocalDate.now());
            payment.setPaidAmount(payment.getEmiAmount());
            payment.setRazorpayPaymentId(request.getRazorpayPaymentId());
            payment.setRazorpaySignature(request.getRazorpaySignature());
            paymentRepository.save(payment);

            // Create transaction record
            Loan loan = payment.getLoan();
            User lender = loan.getLender();
            User borrower = payment.getBorrower();

            Transaction transaction = Transaction.builder()
                .loan(loan)
                .payment(payment)
                .sender(lender)
                .receiver(borrower)
                .amount(payment.getEmiAmount())
                .transactionType("PAYMENT_RECEIVED")
                .transactionDate(LocalDateTime.now())
                .description("EMI payment received via Razorpay")
                .build();

            transactionRepository.save(transaction);

            // Send email notifications to both lender and borrower
            log.info("Sending payment notification emails to lender: {} and borrower: {}", lender.getEmail(), borrower.getEmail());
            sendPaymentReceivedEmailToBorrower(borrower, payment, lender);
            sendPaymentMadeEmailToLender(lender, payment, borrower);
            log.info("Payment notification emails sent successfully");

            // Send notifications to both parties
            notificationService.createNotification(
                borrower.getId(),
                "Payment Received",
                String.format("You have received payment of ₹%.2f for EMI due on %s",
                    payment.getEmiAmount(), payment.getDueDate())
            );

            notificationService.createNotification(
                lender.getId(),
                "Payment Sent",
                String.format("You have successfully sent payment of ₹%.2f for EMI due on %s",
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
            SecretKeySpec secretKey = new SecretKeySpec(razorpayKeySecret.getBytes(), "HmacSHA256");
            mac.init(secretKey);

            byte[] hash = mac.doFinal(data.getBytes());
            String expectedSignature = Base64.getEncoder().encodeToString(hash);

            return expectedSignature.equals(signature);
        } catch (NoSuchAlgorithmException | InvalidKeyException e) {
            log.error("Error verifying payment signature: {}", e.getMessage());
            return false;
        }
    }

    private void sendPaymentReceivedEmailToBorrower(User borrower, Payment payment, User lender) {
        try {
            String subject = "Payment Received - Loan EMI";
            String body = String.format(
                "Dear %s,\n\n" +
                "You have received a payment for your loan EMI.\n\n" +
                "Payment Details:\n" +
                "- Amount: ₹%.2f\n" +
                "- Due Date: %s\n" +
                "- Payment Date: %s\n" +
                "- Lender: %s\n" +
                "- Loan ID: %d\n\n" +
                "Thank you for using our platform.\n\n" +
                "Best regards,\n" +
                "Loan Ledger Team",
                borrower.getName(),
                payment.getEmiAmount(),
                payment.getDueDate(),
                payment.getPaidDate(),
                lender.getName(),
                payment.getLoan().getId()
            );

            emailService.sendEmail(borrower.getEmail(), subject, body);
            log.info("Payment received email sent to borrower: {}", borrower.getEmail());
        } catch (Exception e) {
            log.error("Failed to send payment received email to borrower: {}", e.getMessage());
        }
    }

    private void sendPaymentMadeEmailToLender(User lender, Payment payment, User borrower) {
        try {
            String subject = "Payment Sent Successfully - Loan EMI";
            String body = String.format(
                "Dear %s,\n\n" +
                "Your payment has been processed successfully.\n\n" +
                "Payment Details:\n" +
                "- Amount: ₹%.2f\n" +
                "- Due Date: %s\n" +
                "- Payment Date: %s\n" +
                "- Borrower: %s\n" +
                "- Loan ID: %d\n" +
                "- Transaction ID: %s\n\n" +
                "The borrower has been notified of the payment receipt.\n\n" +
                "Thank you for using our platform.\n\n" +
                "Best regards,\n" +
                "Loan Ledger Team",
                lender.getName(),
                payment.getEmiAmount(),
                payment.getDueDate(),
                payment.getPaidDate(),
                borrower.getName(),
                payment.getLoan().getId(),
                payment.getRazorpayPaymentId() != null ? payment.getRazorpayPaymentId() : "N/A"
            );

            emailService.sendEmail(lender.getEmail(), subject, body);
            log.info("Payment confirmation email sent to lender: {}", lender.getEmail());
        } catch (Exception e) {
            log.error("Failed to send payment confirmation email to lender: {}", e.getMessage());
        }
    }
}