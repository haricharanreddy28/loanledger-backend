package com.loanSystem.security;

import com.loanSystem.entity.User;
import com.loanSystem.enums.Role;
import com.loanSystem.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.*;
import org.springframework.stereotype.Service;
import java.util.Collections;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserDetailsServiceImpl implements UserDetailsService {

    private final UserRepository userRepository;

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("User not found with email: " + email));

        String credential = user.getRole() == Role.ADMIN ? user.getPassword() : user.getPin();
        if (credential == null || credential.isEmpty()) {
            log.error("No secure credentials found for user: {}", email);
            throw new UsernameNotFoundException("Incomplete user profile: missing credentials");
        }

        return new org.springframework.security.core.userdetails.User(
                user.getEmail(),
                credential,
                Collections.singletonList(new SimpleGrantedAuthority("ROLE_" + user.getRole().name()))
        );
    }
}
