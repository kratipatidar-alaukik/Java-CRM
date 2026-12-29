package com.crm.backend.modules.module15_notification_management;

import com.crm.backend.modules.module01_auth_user_management.entity.Role;
import com.crm.backend.modules.module01_auth_user_management.entity.RoleName;
import com.crm.backend.modules.module01_auth_user_management.entity.User;
import com.crm.backend.modules.module01_auth_user_management.repository.UserRepository;
import com.crm.backend.modules.module15_notification_management.dto.NotificationResponse;
import com.crm.backend.modules.module15_notification_management.entity.Notification;
import com.crm.backend.modules.module15_notification_management.entity.NotificationType;
import com.crm.backend.modules.module15_notification_management.mapper.NotificationMapper;
import com.crm.backend.modules.module15_notification_management.repository.NotificationRepository;
import com.crm.backend.modules.module15_notification_management.service.NotificationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock private NotificationRepository notificationRepository;
    @Mock private UserRepository userRepository;
    @Spy  private NotificationMapper notificationMapper = new NotificationMapper();

    @InjectMocks
    private NotificationService notificationService;

    @Test
    void createNotificationIfAbsentRecentlySkipsDuplicateWithinWindow() {
        Instant since = Instant.now().minus(24, ChronoUnit.HOURS);
        when(notificationRepository.existsByUserIdAndTitleAndEntityTypeAndEntityIdAndCreatedAtAfter(
                10L, "Task Overdue", "Task", 55L, since
        )).thenReturn(true);

        notificationService.createNotificationIfAbsentRecently(
                10L, "Task Overdue", "Overdue message", NotificationType.TASK_ASSIGNED, "Task", 55L, since
        );

        verify(notificationRepository, never()).save(any());
    }

    @Test
    void createNotificationIfAbsentRecentlyCreatesWhenNoRecentAlertExists() {
        Instant since = Instant.now().minus(24, ChronoUnit.HOURS);
        User user = makeUser(10L);

        when(notificationRepository.existsByUserIdAndTitleAndEntityTypeAndEntityIdAndCreatedAtAfter(
                10L, "Task Overdue", "Task", 55L, since
        )).thenReturn(false);
        when(userRepository.findById(10L)).thenReturn(Optional.of(user));
        when(notificationRepository.save(any(Notification.class))).thenAnswer(inv -> inv.getArgument(0));

        notificationService.createNotificationIfAbsentRecently(
                10L, "Task Overdue", "Overdue message", NotificationType.TASK_ASSIGNED, "Task", 55L, since
        );

        verify(notificationRepository).save(any(Notification.class));
    }

    @Test
    void markAsReadMarksNotificationAndReturnsUpdatedResponse() {
        User user = makeUser(10L);
        Notification notification = Notification.create(
                user, "New Lead Assigned", "Lead assigned to you", NotificationType.LEAD_ASSIGNED, "Lead", 7L
        );
        notification.setId(99L);

        when(notificationRepository.findByIdAndUserId(99L, 10L)).thenReturn(Optional.of(notification));
        when(notificationRepository.save(any(Notification.class))).thenAnswer(inv -> inv.getArgument(0));

        NotificationResponse response = notificationService.markAsRead(99L, 10L);

        assertEquals(99L, response.getId());
        assertTrue(response.getIsRead());
    }

    private User makeUser(Long id) {
        Role role = new Role();
        role.setId(4L);
        role.setName(RoleName.EMPLOYEE);
        role.setHierarchyLevel(4);
        role.setPermissions(Set.of());

        User user = new User();
        user.setId(id);
        user.setFirstName("Sales");
        user.setLastName("Rep");
        user.setEmail("rep@crm.com");
        user.setPasswordHash("hashed");
        user.setIsActive(true);
        user.setRole(role);
        return user;
    }
}
