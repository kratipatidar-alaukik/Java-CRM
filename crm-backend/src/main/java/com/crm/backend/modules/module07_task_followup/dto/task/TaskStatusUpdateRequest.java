package com.crm.backend.modules.module07_task_followup.dto.task;

import com.crm.backend.modules.module07_task_followup.entity.TaskStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TaskStatusUpdateRequest {

    @NotNull(message = "Task status is required")
    private TaskStatus status;
}