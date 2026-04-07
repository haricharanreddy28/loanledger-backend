package com.loanSystem.service;

import com.loanSystem.dto.AuditLogDTO;
import com.loanSystem.entity.AuditLog;
import com.loanSystem.mapper.AuditLogMapper;
import com.loanSystem.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;
    private final AuditLogMapper auditLogMapper;

    @Transactional
    public void log(Long userId, String email, String action, String details, String ipAddress) {
        log.info("Audit Log - User: {}, Action: {}, Details: {}", email, action, details);
        AuditLog auditLog = AuditLog.builder()
                .userId(userId)
                .userEmail(email)
                .action(action)
                .details(details)
                .ipAddress(ipAddress)
                .build();
        java.util.Objects.requireNonNull(auditLogRepository.save(auditLog));
    }

    public List<AuditLogDTO> getAllLogs() {
        return auditLogRepository.findAllByOrderByTimestampDesc()
                .stream()
                .map(auditLogMapper::toDTO)
                .collect(Collectors.toList());
    }
}
