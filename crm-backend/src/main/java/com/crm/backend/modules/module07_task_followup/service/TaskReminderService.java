package com.crm.backend.modules.module07_task_followup.service;

import com.crm.backend.modules.module07_task_followup.entity.Task;
import com.crm.backend.modules.module07_task_followup.repository.TaskRepository;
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

    @Scheduled(fixedRate = 900_000)
    @Transactional(readOnly = true)
    public List<Task> checkUpcomingTaskReminders() {
        Instant now = Instant.now();
        Instant nextHour = now.plus(1, ChronoUnit.HOURS);
        List<Task> upcoming = taskRepository.findUpcomingDueBetween(now, nextHour);
        if (!upcoming.isEmpty()) {
            log.info("Task reminder check: {} task(s) due within the next hour", upcoming.size());
        }
        return upcoming;
    }
}