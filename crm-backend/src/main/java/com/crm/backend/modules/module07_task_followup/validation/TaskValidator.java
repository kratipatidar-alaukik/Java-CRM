package com.crm.backend.modules.module07_task_followup.validation;

import com.crm.backend.common.exception.CrmException;
import com.crm.backend.modules.module01_auth_user_management.entity.User;
import com.crm.backend.modules.module01_auth_user_management.repository.UserRepository;
import com.crm.backend.modules.module07_task_followup.entity.TaskStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
@RequiredArgsConstructor
public class TaskValidator {

    private final UserRepository userRepository;

    public void validateDueDateForCreate(Instant dueDate) {
        if (dueDate == null || dueDate.isBefore(Instant.now().minusSeconds(60))) {
            throw CrmException.badRequest("Task due date must be in the future");
        }
    }

    public User validateAssigneeExists(Long assigneeId) {
        return userRepository.findByIdWithDetails(assigneeId)
                .orElseThrow(() -> CrmException.notFound("Assignee user not found with id: " + assigneeId));
    }

    public void validateStatusTransition(TaskStatus current, TaskStatus target) {
        if (current == target) {
            return;
        }
        if (current == TaskStatus.COMPLETED || current == TaskStatus.CANCELLED) {
            throw CrmException.badRequest(
                    "Cannot transition task from terminal status " + current + " to " + target
            );
        }
    }
}