package com.loanSystem.config;

import com.loanSystem.entity.User;
import com.loanSystem.enums.Role;
import com.loanSystem.enums.UserStatus;
import com.loanSystem.repository.UserRepository;
import com.loanSystem.util.PhoneUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;



@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${admin.email}")
    private String adminEmail;

    @Value("${admin.password}")
    private String adminPassword;

    @Value("${analyst.email}")
    private String analystEmail;

    @Value("${analyst.mobile}")
    private String analystMobile;

    @Value("${analyst.pin}")
    private String analystPin;

    @Override
    public void run(String... args) {
        seedAdminUser();
        seedAnalystUser();
    }

    private void seedAdminUser() {
        User admin = userRepository.findByEmail(adminEmail).orElse(new User());
        
        admin.setName("Super Admin");
        admin.setEmail(adminEmail);
        admin.setPassword(passwordEncoder.encode(adminPassword));
        // Use a deterministic, normalized dummy mobile for admin (must be unique).
        admin.setMobile(PhoneUtil.normalize("+10000000000"));
        admin.setMobileVerified(true);
        admin.setRole(Role.ADMIN);
        admin.setStatus(UserStatus.ACTIVE);
        admin.setApproved(true);
        admin.setPinHash(null);
        
        userRepository.save(admin);
        log.info("Admin user synchronized: {}", adminEmail);
    }

    private void seedAnalystUser() {
        String normalizedMobile = PhoneUtil.normalize(analystMobile);
        if (normalizedMobile == null || normalizedMobile.isBlank()) {
            log.warn("Analyst seed skipped: analyst.mobile is empty");
            return;
        }

        // Prefer email identity; if mobile already exists under another email, don't overwrite.
        User analyst = userRepository.findByEmail(analystEmail).orElse(null);
        if (analyst == null && userRepository.existsByMobile(normalizedMobile)) {
            log.warn("Analyst seed skipped: mobile already used by another account ({})", normalizedMobile);
            return;
        }
        if (analyst == null) analyst = new User();

        analyst.setName("Test Analyst");
        analyst.setEmail(analystEmail);
        analyst.setMobile(normalizedMobile);
        analyst.setMobileVerified(true);
        analyst.setRole(Role.ANALYST);
        analyst.setStatus(UserStatus.ACTIVE);
        analyst.setApproved(true);

        // Analyst uses PIN-based login (6 digits)
        if (analystPin != null && !analystPin.trim().isEmpty()) {
            analyst.setPin(passwordEncoder.encode(analystPin.trim()));
        }
        analyst.setPassword(null);
        analyst.setPinHash(null);

        userRepository.save(analyst);
        log.info("Analyst user synchronized: {}", analystEmail);
    }
}
