package com.crm.backend.modules.module15_notification_management.controller;

import com.crm.backend.common.dto.ApiResponse;
import com.crm.backend.common.dto.PagedResponse;
import com.crm.backend.modules.module15_notification_management.dto.NotificationResponse;
import com.crm.backend.modules.module15_notification_management.dto.UnreadCountResponse;
import com.crm.backend.modules.module15_notification_management.service.NotificationService;
import com.crm.backend.security.principal.CustomUserDetails;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
@Tag(name = "Notifications", description = "In-app notification feed and unread counter endpoints")
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping
    @Operation(summary = "Get current user's notifications")
    public ResponseEntity<ApiResponse<PagedResponse<NotificationResponse>>> getMyNotifications(
            @RequestParam(defaultValue = "false") boolean unreadOnly,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal CustomUserDetails currentUser
    ) {
        Pageable pageable = PageRequest.of(page, Math.min(size, 100));
        return ResponseEntity.ok(ApiResponse.ok(
                notificationService.getMyNotifications(currentUser.getId(), unreadOnly, pageable)
        ));
    }

    @GetMapping("/unread-count")
    @Operation(summary = "Get unread notification count for badge display")
    public ResponseEntity<ApiResponse<UnreadCountResponse>> getUnreadCount(
            @AuthenticationPrincipal CustomUserDetails currentUser
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                notificationService.getUnreadCount(currentUser.getId())
        ));
    }

    @PatchMapping("/{id}/read")
    @Operation(summary = "Mark a single notification as read")
    public ResponseEntity<ApiResponse<NotificationResponse>> markAsRead(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails currentUser
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Notification marked as read",
                notificationService.markAsRead(id, currentUser.getId())
        ));
    }

    @PatchMapping("/read-all")
    @Operation(summary = "Mark all unread notifications as read")
    public ResponseEntity<ApiResponse<Map<String, Integer>>> markAllAsRead(
            @AuthenticationPrincipal CustomUserDetails currentUser
    ) {
        int updated = notificationService.markAllAsRead(currentUser.getId());
        return ResponseEntity.ok(ApiResponse.ok(
                "All notifications marked as read",
                Map.of("updatedCount", updated)
        ));
    }
}