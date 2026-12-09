package com.crm.backend.modules.module07_task_followup.dto.task;

import com.crm.backend.modules.module07_task_followup.entity.TaskPriority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
public class UpdateTaskRequest {

    @NotBlank(message = "Task title is required")
    @Size(max = 200, message = "Title must not exceed 200 characters")
    private String title;

    @Size(max = 1500, message = "Description must not exceed 1500 characters")
    private String description;

    private Long assigneeId;

    private Long leadId;

    private Long contactId;

    private Long dealId;

    @NotNull(message = "Priority is required")
    private TaskPriority priority;

    @NotNull(message = "Due date is required")
    private Instant dueDate;
}