package com.loanSystem.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AuditLogDTO {
    private Long id;
    private Long userId;
    private String userEmail;
    private String action;
    private String details;
    private LocalDateTime timestamp;
    private String ipAddress;
}
