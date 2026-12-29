package com.crm.backend.modules.module15_notification_management.dto;

import com.crm.backend.modules.module15_notification_management.entity.NotificationType;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
public class NotificationResponse {

    private final Long id;
    private final String title;
    private final String message;
    private final NotificationType type;
    private final String entityType;
    private final Long entityId;
    private final Boolean isRead;
    private final Instant readAt;
    private final Instant createdAt;
}