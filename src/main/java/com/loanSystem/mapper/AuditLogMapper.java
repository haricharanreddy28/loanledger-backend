package com.loanSystem.mapper;

import com.loanSystem.dto.AuditLogDTO;
import com.loanSystem.entity.AuditLog;
import org.springframework.stereotype.Component;

@Component
public class AuditLogMapper {
    public AuditLogDTO toDTO(AuditLog log) {
        if (log == null) return null;
        return AuditLogDTO.builder()
                .id(log.getId())
                .userId(log.getUserId())
                .userEmail(log.getUserEmail())
                .action(log.getAction())
                .details(log.getDetails())
                .timestamp(log.getTimestamp())
                .ipAddress(log.getIpAddress())
                .build();
    }
}
