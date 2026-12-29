package com.crm.backend.modules.module15_notification_management.service;

import com.crm.backend.common.dto.PagedResponse;
import com.crm.backend.common.exception.CrmException;
import com.crm.backend.modules.module01_auth_user_management.entity.User;
import com.crm.backend.modules.module01_auth_user_management.repository.UserRepository;
import com.crm.backend.modules.module15_notification_management.dto.NotificationResponse;
import com.crm.backend.modules.module15_notification_management.dto.UnreadCountResponse;
import com.crm.backend.modules.module15_notification_management.entity.Notification;
import com.crm.backend.modules.module15_notification_management.entity.NotificationType;
import com.crm.backend.modules.module15_notification_management.mapper.NotificationMapper;
import com.crm.backend.modules.module15_notification_management.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final NotificationMapper notificationMapper;

    @Transactional
    public void createNotification(
            Long targetUserId,
            String title,
            String message,
            NotificationType type,
            String entityType,
            Long entityId
    ) {
        if (targetUserId == null) {
            return;
        }
        User user = userRepository.findById(targetUserId).orElse(null);
        if (user == null || !Boolean.TRUE.equals(user.getIsActive())) {
            return;
        }

        Notification notification = Notification.create(user, title, message, type, entityType, entityId);
        notificationRepository.save(notification);
    }

    @Transactional
    public void createNotificationIfAbsentRecently(
            Long targetUserId,
            String title,
            String message,
            NotificationType type,
            String entityType,
            Long entityId,
            Instant since
    ) {
        if (targetUserId == null || entityType == null || entityId == null || since == null) {
            return;
        }
        if (notificationRepository.existsByUserIdAndTitleAndEntityTypeAndEntityIdAndCreatedAtAfter(
                targetUserId, title, entityType, entityId, since)) {
            return;
        }
        createNotification(targetUserId, title, message, type, entityType, entityId);
    }

    @Transactional(readOnly = true)
    public PagedResponse<NotificationResponse> getMyNotifications(
            Long userId,
            boolean unreadOnly,
            Pageable pageable
    ) {
        Page<NotificationResponse> page = (unreadOnly
                ? notificationRepository.findByUserIdAndIsReadFalseOrderByCreatedAtDesc(userId, pageable)
                : notificationRepository.findByUserIdOrderByCreatedAtDesc(userId, pageable))
                .map(notificationMapper::toResponse);

        return PagedResponse.from(page);
    }

    @Transactional(readOnly = true)
    public UnreadCountResponse getUnreadCount(Long userId) {
        return new UnreadCountResponse(notificationRepository.countByUserIdAndIsReadFalse(userId));
    }

    @Transactional
    public NotificationResponse markAsRead(Long notificationId, Long userId) {
        Notification notification = notificationRepository.findByIdAndUserId(notificationId, userId)
                .orElseThrow(() -> CrmException.notFound("Notification not found with id: " + notificationId));
        notification.markAsRead();
        return notificationMapper.toResponse(notificationRepository.save(notification));
    }

    @Transactional
    public int markAllAsRead(Long userId) {
        return notificationRepository.markAllAsReadForUser(userId, Instant.now());
    }
}