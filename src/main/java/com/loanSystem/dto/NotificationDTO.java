package com.loanSystem.dto;

import com.loanSystem.enums.Role;
import lombok.*;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NotificationDTO {
    private Long id;
    private Long userId;
    private Role role;
    private String message;
    private boolean isRead;
    private LocalDateTime createdAt;
}
