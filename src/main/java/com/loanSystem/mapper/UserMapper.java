package com.loanSystem.mapper;
import com.loanSystem.dto.UserDTO;
import com.loanSystem.entity.User;
import org.springframework.stereotype.Component;
@Component
public class UserMapper {
    public UserDTO toDTO(User user) {
        if (user == null) return null;
        return UserDTO.builder()
                .id(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .role(user.getRole())
                .status(user.getStatus())
                .approved(user.isApproved())
                .flagged(user.isFlagged())
                .createdAt(user.getCreatedAt())
                .build();
    }
    public User toEntity(UserDTO userDTO) {
        if (userDTO == null) return null;
        return User.builder()
                .id(userDTO.getId())
                .name(userDTO.getName())
                .email(userDTO.getEmail())
                .role(userDTO.getRole())
                .status(userDTO.getStatus())
                .approved(userDTO.isApproved())
                .flagged(userDTO.isFlagged())
                .createdAt(userDTO.getCreatedAt())
                .build();
    }
}
