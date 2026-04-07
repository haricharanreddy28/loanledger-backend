package com.loanSystem.config;

import com.twilio.Twilio;
import jakarta.annotation.PostConstruct;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Slf4j
@Data
@Configuration
@ConfigurationProperties(prefix = "twilio")
public class TwilioConfig {

    private Account account;
    private Auth auth;
    private Phone phone;

    @Data
    public static class Account {
        private String sid;
    }

    @Data
    public static class Auth {
        private String token;
    }

    @Data
    public static class Phone {
        private String number;
    }

    @PostConstruct
    public void init() {
        if (account == null || account.getSid() == null || account.getSid().isEmpty() ||
            auth == null || auth.getToken() == null || auth.getToken().isEmpty()) {
            log.error("Twilio Account SID and Auth Token must be configured!");
            throw new IllegalStateException("Twilio credentials are missing");
        }
        Twilio.init(account.getSid(), auth.getToken());
        log.info("Twilio initialized with Account SID: {}", account.getSid());
    }

    public String getPhoneNumber() {
        return phone != null ? phone.getNumber() : null;
    }
}
