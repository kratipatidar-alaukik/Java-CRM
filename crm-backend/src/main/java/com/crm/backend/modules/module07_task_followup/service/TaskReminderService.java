package com.crm.backend.modules.module07_task_followup.service;

import com.crm.backend.modules.module07_task_followup.entity.Task;
import com.crm.backend.modules.module07_task_followup.repository.TaskRepository;
import com.crm.backend.modules.module15_notification_management.entity.NotificationType;
import com.crm.backend.modules.module15_notification_management.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class TaskReminderService {

    private final TaskRepository taskRepository;
    private final NotificationService notificationService;

    @Scheduled(fixedRate = 900_000, initialDelay = 45_000)
    @Transactional
    public List<Task> checkUpcomingTaskReminders() {
        Instant now = Instant.now();
        Instant nextHour = now.plus(1, ChronoUnit.HOURS);
        List<Task> upcoming = taskRepository.findUpcomingDueBetween(now, nextHour);
        if (!upcoming.isEmpty()) {
            log.info("Task reminder check: {} task(s) due within the next hour", upcoming.size());
            Instant dedupeSince = now.minus(2, ChronoUnit.HOURS);
            for (Task task : upcoming) {
                if (task.getAssignee() != null) {
                    notificationService.createNotificationIfAbsentRecently(
                            task.getAssignee().getId(),
                            "Task Due Soon",
                            "Reminder: Task \"" + task.getTitle() + "\" is due within 1 hour.",
                            NotificationType.TASK_ASSIGNED,
                            "Task",
                            task.getId(),
                            dedupeSince
                    );
                }
            }
        }
        return upcoming;
    }
}