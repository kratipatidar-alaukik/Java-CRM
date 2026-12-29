package com.crm.backend.modules.module07_task_followup.dto.task;

import com.crm.backend.modules.module07_task_followup.entity.TaskPriority;
import com.crm.backend.modules.module07_task_followup.entity.TaskStatus;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
public class TaskSummaryResponse {

    private final Long id;
    private final String title;
    private final TaskStatus status;
    private final TaskPriority priority;
    private final Instant dueDate;
    private final boolean overdue;
}