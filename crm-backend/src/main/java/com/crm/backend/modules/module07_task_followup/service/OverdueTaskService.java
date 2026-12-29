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
public class OverdueTaskService {

    private final TaskRepository taskRepository;
    private final NotificationService notificationService;

    @Scheduled(fixedRate = 1_800_000, initialDelay = 60_000)
    @Transactional
    public List<Task> detectOverdueTasks() {
        Instant now = Instant.now();
        List<Task> overdue = taskRepository.findAllOverdue(now);
        if (!overdue.isEmpty()) {
            log.warn("Overdue task scan detected {} overdue pending/in-progress task(s)", overdue.size());
            Instant dedupeSince = now.minus(24, ChronoUnit.HOURS);
            for (Task task : overdue) {
                if (task.getAssignee() != null) {
                    notificationService.createNotificationIfAbsentRecently(
                            task.getAssignee().getId(),
                            "Task Overdue",
                            "Task \"" + task.getTitle() + "\" is overdue and requires action.",
                            NotificationType.TASK_ASSIGNED,
                            "Task",
                            task.getId(),
                            dedupeSince
                    );
                }
            }
        }
        return overdue;
    }
}
