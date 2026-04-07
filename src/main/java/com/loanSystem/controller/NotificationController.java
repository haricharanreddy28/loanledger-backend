package com.loanSystem.controller;

import com.loanSystem.dto.NotificationDTO;
import com.loanSystem.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
@CrossOrigin(originPatterns = "*")
public class NotificationController {

    private final NotificationService notificationService;

    /**
     * GET /api/notifications
     * Returns all notifications for the authenticated user.
     */
    @GetMapping
    public ResponseEntity<List<NotificationDTO>> getNotifications(Authentication authentication) {
        String email = authentication.getName();
        return ResponseEntity.ok(notificationService.getNotificationsForUser(email));
    }

    /**
     * GET /api/notifications/unread-count
     * Returns count of unread notifications for badge display.
     */
    @GetMapping("/unread-count")
    public ResponseEntity<Map<String, Long>> getUnreadCount(Authentication authentication) {
        String email = authentication.getName();
        long count = notificationService.getUnreadCount(email);
        return ResponseEntity.ok(Map.of("count", count));
    }

    /**
     * PUT /api/notifications/mark-read
     * Marks all notifications as read for the authenticated user.
     */
    @PutMapping("/mark-read")
    public ResponseEntity<Map<String, String>> markAllRead(Authentication authentication) {
        String email = authentication.getName();
        notificationService.markAllRead(email);
        return ResponseEntity.ok(Map.of("status", "All notifications marked as read"));
    }
}
