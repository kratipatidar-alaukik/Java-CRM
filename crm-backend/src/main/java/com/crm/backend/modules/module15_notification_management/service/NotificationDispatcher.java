package com.crm.backend.modules.module15_notification_management.service;

import com.crm.backend.modules.module15_notification_management.event.CrmNotificationEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationDispatcher {

    private final NotificationService notificationService;

    @EventListener
    public void onCrmNotificationEvent(CrmNotificationEvent event) {
        log.debug("Dispatching notification [{}] to user {}", event.getType(), event.getTargetUserId());
        notificationService.createNotification(
                event.getTargetUserId(),
                event.getTitle(),
                event.getMessage(),
                event.getType(),
                event.getEntityType(),
                event.getEntityId()
        );
    }
}