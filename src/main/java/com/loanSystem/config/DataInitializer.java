package com.loanSystem.config;

import com.loanSystem.entity.User;
import com.loanSystem.enums.Role;
import com.loanSystem.enums.UserStatus;
import com.loanSystem.repository.UserRepository;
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

    @Override
    public void run(String... args) {
        seedAdminUser();
    }

    private void seedAdminUser() {
        User admin = userRepository.findByEmail(adminEmail).orElse(new User());
        
        admin.setName("Super Admin");
        admin.setEmail(adminEmail);
        admin.setPassword(passwordEncoder.encode(adminPassword));
        admin.setMobile("0000000000"); // Default mobile for admin
        admin.setMobileVerified(true);
        admin.setRole(Role.ADMIN);
        admin.setStatus(UserStatus.ACTIVE);
        admin.setApproved(true);
        admin.setPinHash(null);
        
        userRepository.save(admin);
        log.info("Admin user synchronized: {}", adminEmail);
    }
}
