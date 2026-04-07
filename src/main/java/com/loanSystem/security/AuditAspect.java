package com.loanSystem.security;

import com.loanSystem.entity.User;
import com.loanSystem.repository.UserRepository;
import com.loanSystem.service.AuditLogService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.lang.reflect.Method;
import java.util.Arrays;

@Aspect
@Component
@RequiredArgsConstructor
@Slf4j
public class AuditAspect {

    private final AuditLogService auditLogService;
    private final UserRepository userRepository;

    @AfterReturning(pointcut = "@annotation(AuditAction)", returning = "result")
    public void auditLog(JoinPoint joinPoint, Object result) {
        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication == null || !authentication.isAuthenticated()) {
                return;
            }

            String email = authentication.getName();
            User user = userRepository.findByEmail(email).orElse(null);
            Long userId = (user != null) ? user.getId() : null;

            MethodSignature signature = (MethodSignature) joinPoint.getSignature();
            Method method = signature.getMethod();
            AuditAction auditAction = method.getAnnotation(AuditAction.class);

            String action = auditAction.value().isEmpty() ? method.getName() : auditAction.value();
            String details = String.format("Method: %s, Args: %s", 
                    method.getName(), 
                    Arrays.toString(joinPoint.getArgs()));

            HttpServletRequest request = ((ServletRequestAttributes) RequestContextHolder.currentRequestAttributes()).getRequest();
            String ipAddress = request.getRemoteAddr();

            auditLogService.log(userId, email, action, details, ipAddress);

        } catch (Exception e) {
            log.error("Failed to record audit log", e);
        }
    }
}
