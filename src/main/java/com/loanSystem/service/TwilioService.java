package com.loanSystem.service;

import com.loanSystem.config.TwilioConfig;
import com.twilio.exception.ApiException;
import com.twilio.rest.api.v2010.account.Message;
import com.twilio.type.PhoneNumber;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import com.loanSystem.util.PhoneUtil;

@Slf4j
@Service
@RequiredArgsConstructor
public class TwilioService {

    private final TwilioConfig twilioConfig;

    /**
     * Sends an OTP via SMS using Twilio.
     * @param toMobile Target mobile number (must be in E.164 format or with country code)
     * @param otp The 6-digit OTP code
     */
    public void sendOtp(String toMobile, String otp) {
        if (toMobile == null || toMobile.isEmpty()) {
            throw new IllegalArgumentException("Target mobile number is required");
        }

        String formattedTo = PhoneUtil.normalize(toMobile);
        String fromNumber = PhoneUtil.normalize(twilioConfig.getPhoneNumber());
        if (fromNumber == null || fromNumber.isBlank()) {
            throw new IllegalStateException("Twilio phone number must be configured");
        }

        log.info("Sending OTP {} to {} via Twilio SMS ({})", otp, formattedTo, fromNumber);

        try {
            Message message = Message.creator(
                    new PhoneNumber(formattedTo),
                    new PhoneNumber(fromNumber),
                    "Your Loan System verification code is: " + otp + ". This code is valid for 5 minutes."
            ).create();
            log.info("OTP successfully sent to {} (sid={})", formattedTo, message.getSid());
        } catch (ApiException e) {
            log.error("Twilio API Exception: Code {}, Message: {}", e.getCode(), e.getMessage());
            throw new RuntimeException("Failed to send OTP: " + e.getMessage());
        } catch (Exception e) {
            log.error("Unexpected error sending OTP: {}", e.getMessage(), e);
            throw new RuntimeException("An unexpected error occurred while sending OTP.");
        }
    }
}