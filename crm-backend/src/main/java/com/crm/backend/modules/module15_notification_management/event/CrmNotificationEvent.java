package com.crm.backend.modules.module15_notification_management.event;

import com.crm.backend.modules.module15_notification_management.entity.NotificationType;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public class CrmNotificationEvent {

    private final Long targetUserId;
    private final String title;
    private final String message;
    private final NotificationType type;
    private final String entityType;
    private final Long entityId;
}