package com.springdemo.educationsystem.Controller;

import com.springdemo.educationsystem.DTO.NotificationDTO;
import com.springdemo.educationsystem.Security.AuthInterceptor;
import com.springdemo.educationsystem.Service.NotificationService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** Аутентификация — в AuthInterceptor; userId — из атрибута запроса. */
@RestController
@RequestMapping("/api/notifications")
@CrossOrigin("*")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public ResponseEntity<?> getUserNotifications(@RequestAttribute(AuthInterceptor.USER_ID) Long userId) {
        List<NotificationDTO> notifications = notificationService.getUserNotifications(userId);
        return ResponseEntity.ok(notifications);
    }

    @GetMapping("/unread")
    public ResponseEntity<?> getUnreadNotifications(@RequestAttribute(AuthInterceptor.USER_ID) Long userId) {
        List<NotificationDTO> notifications = notificationService.getUnreadNotifications(userId);
        return ResponseEntity.ok(notifications);
    }

    @GetMapping("/unread-count")
    public ResponseEntity<?> getUnreadCount(@RequestAttribute(AuthInterceptor.USER_ID) Long userId) {
        long count = notificationService.getUnreadCount(userId);
        return ResponseEntity.ok(Map.of("count", count));
    }

    @PostMapping("/{notificationId}/mark-read")
    public ResponseEntity<?> markAsRead(@PathVariable Long notificationId) {
        try {
            notificationService.markAsRead(notificationId);
            return ResponseEntity.ok(Map.of("message", "Notification marked as read"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    // НОВЫЙ ЭНДПОИНТ ДЛЯ СКРЫТИЯ УВЕДОМЛЕНИЯ
    @PostMapping("/{notificationId}/hide")
    public ResponseEntity<?> hideNotification(@PathVariable Long notificationId) {
        try {
            notificationService.hideNotification(notificationId);
            return ResponseEntity.ok(Map.of("message", "Notification hidden"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/mark-all-read")
    public ResponseEntity<?> markAllAsRead(@RequestAttribute(AuthInterceptor.USER_ID) Long userId) {
        notificationService.markAllAsRead(userId);
        return ResponseEntity.ok(Map.of("message", "All notifications marked as read"));
    }
}
