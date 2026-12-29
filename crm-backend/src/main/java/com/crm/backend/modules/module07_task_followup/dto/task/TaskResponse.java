package com.crm.backend.modules.module07_task_followup.dto.task;

import com.crm.backend.modules.module07_task_followup.entity.TaskPriority;
import com.crm.backend.modules.module07_task_followup.entity.TaskStatus;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
public class TaskResponse {

    private final Long id;
    private final String title;
    private final String description;
    private final Long assigneeId;
    private final String assigneeName;
    private final Long createdById;
    private final String createdByName;
    private final Long leadId;
    private final Long contactId;
    private final String contactName;
    private final Long dealId;
    private final TaskStatus status;
    private final TaskPriority priority;
    private final Instant dueDate;
    private final Instant completedAt;
    private final boolean overdue;
    private final Instant createdAt;
    private final Instant updatedAt;
}