package com.loanSystem.service;

import com.loanSystem.dto.NotificationDTO;
import com.loanSystem.entity.Notification;
import com.loanSystem.entity.User;
import com.loanSystem.enums.Role;
import com.loanSystem.exception.ResourceNotFoundException;
import com.loanSystem.repository.NotificationRepository;
import com.loanSystem.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final SimpMessagingTemplate messagingTemplate;

    /**
     * Core method: creates a notification for a single user by userId and pushes via WebSocket.
     */
    @Transactional
    public void createNotification(Long userId, Role role, String message) {
        Notification notification = Notification.builder()
                .userId(userId)
                .role(role)
                .message(message)
                .build();
        Notification saved = Objects.requireNonNull(notificationRepository.save(notification));
        
        // Push real-time notification
        try {
            String userIdStr = String.valueOf(userId);
            NotificationDTO dto = toDTO(saved);
            
            // Explicit null check for the template and parameters to satisfy strict static analysis
            if (messagingTemplate != null) {
                messagingTemplate.convertAndSendToUser(
                    Objects.requireNonNull(userIdStr), 
                    "/queue/notifications", 
                    Objects.requireNonNull(dto)
                );
            }
        } catch (Exception e) {
            log.error("Failed to send real-time notification to userId={}: {}", userId, e.getMessage());
        }
    }

    /**
     * Broadcast notification to ALL users of the given role.
     */
    @Transactional
    public void broadcastToRole(Role role, String message) {
        List<User> users = userRepository.findByRole(role);
        for (User user : users) {
            createNotification(user.getId(), role, message);
        }
        log.info("Broadcast notification to {} users with role={}", users.size(), role);
    }

    /**
     * Get all notifications for logged-in user (by email), newest first.
     */
    @Transactional(readOnly = true)
    public List<NotificationDTO> getNotificationsForUser(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", email));
        return notificationRepository.findByUserIdOrderByCreatedAtDesc(user.getId())
                .stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    /**
     * Returns unread notification count for logged-in user.
     */
    @Transactional(readOnly = true)
    public long getUnreadCount(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", email));
        return notificationRepository.countByUserIdAndIsRead(user.getId(), false);
    }

    /**
     * Marks all notifications as read for logged-in user.
     */
    @Transactional
    public void markAllRead(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", email));
        int updated = notificationRepository.markAllReadByUserId(user.getId());
        log.info("Marked {} notifications as read for userId={}", updated, user.getId());
    }

    private NotificationDTO toDTO(Notification n) {
        return NotificationDTO.builder()
                .id(n.getId())
                .userId(n.getUserId())
                .role(n.getRole())
                .message(n.getMessage())
                .isRead(n.isRead())
                .createdAt(n.getCreatedAt())
                .build();
    }
}
