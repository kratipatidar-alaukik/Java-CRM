package com.crm.backend.modules.module07_task_followup.mapper;

import com.crm.backend.modules.module07_task_followup.dto.task.TaskResponse;
import com.crm.backend.modules.module07_task_followup.dto.task.TaskSummaryResponse;
import com.crm.backend.modules.module07_task_followup.entity.Task;
import com.crm.backend.modules.module07_task_followup.entity.TaskStatus;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
public class TaskMapper {

    public TaskResponse toResponse(Task task) {
        return TaskResponse.builder()
                .id(task.getId())
                .title(task.getTitle())
                .description(task.getDescription())
                .assigneeId(task.getAssignee() != null ? task.getAssignee().getId() : null)
                .assigneeName(task.getAssignee() != null ? task.getAssignee().getFullName() : null)
                .createdById(task.getCreatedBy() != null ? task.getCreatedBy().getId() : null)
                .createdByName(task.getCreatedBy() != null ? task.getCreatedBy().getFullName() : null)
                .leadId(task.getLeadId())
                .contactId(task.getContact() != null ? task.getContact().getId() : null)
                .contactName(task.getContact() != null ? task.getContact().getFullName() : null)
                .dealId(task.getDealId())
                .status(task.getStatus())
                .priority(task.getPriority())
                .dueDate(task.getDueDate())
                .completedAt(task.getCompletedAt())
                .overdue(isOverdue(task))
                .createdAt(task.getCreatedAt())
                .updatedAt(task.getUpdatedAt())
                .build();
    }

    public TaskSummaryResponse toSummaryResponse(Task task) {
        return TaskSummaryResponse.builder()
                .id(task.getId())
                .title(task.getTitle())
                .status(task.getStatus())
                .priority(task.getPriority())
                .dueDate(task.getDueDate())
                .overdue(isOverdue(task))
                .build();
    }

    private boolean isOverdue(Task task) {
        return task.getDueDate() != null
                && task.getDueDate().isBefore(Instant.now())
                && (task.getStatus() == TaskStatus.PENDING || task.getStatus() == TaskStatus.IN_PROGRESS);
    }
}