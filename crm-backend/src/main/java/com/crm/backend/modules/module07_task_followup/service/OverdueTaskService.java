package com.crm.backend.modules.module07_task_followup.service;

import com.crm.backend.modules.module07_task_followup.entity.Task;
import com.crm.backend.modules.module07_task_followup.repository.TaskRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class OverdueTaskService {

    private final TaskRepository taskRepository;

    @Scheduled(fixedRate = 1_800_000)
    @Transactional(readOnly = true)
    public List<Task> detectOverdueTasks() {
        List<Task> overdue = taskRepository.findAllOverdue(Instant.now());
        if (!overdue.isEmpty()) {
            log.warn("Overdue task scan detected {} overdue pending/in-progress task(s)", overdue.size());
        }
        return overdue;
    }
}
