package com.loanSystem.dto;
import com.loanSystem.enums.Role;
import com.loanSystem.enums.UserStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class UserDTO {
    private Long id;
    private String name;
    private String email;
    private Role role;
    private UserStatus status;
    private boolean approved;
    private boolean flagged;
    private LocalDateTime createdAt;
}
