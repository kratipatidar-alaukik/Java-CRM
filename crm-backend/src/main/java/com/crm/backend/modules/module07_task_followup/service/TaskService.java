package com.crm.backend.modules.module07_task_followup.service;

import com.crm.backend.common.dto.PagedResponse;
import com.crm.backend.common.exception.CrmException;
import com.crm.backend.modules.module01_auth_user_management.entity.RoleName;
import com.crm.backend.modules.module01_auth_user_management.entity.User;
import com.crm.backend.modules.module01_auth_user_management.repository.UserRepository;
import com.crm.backend.modules.module01_auth_user_management.service.AuditLogService;
import com.crm.backend.modules.module04_contact_management.entity.Contact;
import com.crm.backend.modules.module04_contact_management.repository.ContactRepository;
import com.crm.backend.modules.module07_task_followup.dto.task.CreateTaskRequest;
import com.crm.backend.modules.module07_task_followup.dto.task.TaskResponse;
import com.crm.backend.modules.module07_task_followup.dto.task.TaskStatusUpdateRequest;
import com.crm.backend.modules.module07_task_followup.dto.task.UpdateTaskRequest;
import com.crm.backend.modules.module07_task_followup.entity.Task;
import com.crm.backend.modules.module07_task_followup.entity.TaskPriority;
import com.crm.backend.modules.module07_task_followup.entity.TaskStatus;
import com.crm.backend.modules.module07_task_followup.mapper.TaskMapper;
import com.crm.backend.modules.module07_task_followup.repository.TaskRepository;
import com.crm.backend.modules.module07_task_followup.validation.TaskValidator;
import com.crm.backend.modules.module15_notification_management.entity.NotificationType;
import com.crm.backend.modules.module15_notification_management.event.CrmNotificationEvent;
import com.crm.backend.security.principal.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class TaskService {

    private final TaskRepository taskRepository;
    private final UserRepository userRepository;
    private final ContactRepository contactRepository;
    private final TaskValidator taskValidator;
    private final TaskMapper taskMapper;
    private final AuditLogService auditLogService;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public TaskResponse createTask(CreateTaskRequest request, CustomUserDetails actor, String ipAddress) {
        taskValidator.validateDueDateForCreate(request.getDueDate());

        User actorUser = userRepository.findByIdWithDetails(actor.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));

        User assignee = resolveAssignee(request.getAssigneeId(), actor, actorUser);
        Contact contact = resolveContact(request.getContactId());

        Task task = new Task();
        task.setTitle(request.getTitle().trim());
        task.setDescription(trimOrNull(request.getDescription()));
        task.setAssignee(assignee);
        task.setCreatedBy(actorUser);
        task.setLeadId(request.getLeadId());
        task.setContact(contact);
        task.setDealId(request.getDealId());
        task.setStatus(TaskStatus.PENDING);
        task.setPriority(request.getPriority() != null ? request.getPriority() : TaskPriority.MEDIUM);
        task.setDueDate(request.getDueDate());

        Task saved = taskRepository.save(task);
        notifyTaskAssigned(saved, actorUser);
        auditLogService.log(actorUser, "TASK_CREATED", "Task", saved.getId(), "{\"title\":\"" + saved.getTitle() + "\"}", ipAddress);

        return taskMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public PagedResponse<TaskResponse> listTasks(
            String search,
            TaskStatus status,
            TaskPriority priority,
            Long contactId,
            Long leadId,
            Long dealId,
            boolean overdueOnly,
            Pageable pageable,
            CustomUserDetails actor
    ) {
        Long assigneeScopeId = actor.getRoleName() == RoleName.EMPLOYEE ? actor.getId() : null;
        Long teamLeadScopeId = actor.getRoleName() == RoleName.TEAM_LEAD ? actor.getId() : null;
        boolean excludeSuperAdmin = actor.getRoleName() != RoleName.SUPER_ADMIN;

        Page<TaskResponse> page = taskRepository.searchTasks(
                trimOrNull(search),
                status,
                priority,
                contactId,
                leadId,
                dealId,
                overdueOnly ? Instant.now() : null,
                assigneeScopeId,
                teamLeadScopeId,
                excludeSuperAdmin,
                pageable
        ).map(taskMapper::toResponse);

        return PagedResponse.from(page);
    }

    @Transactional(readOnly = true)
    public TaskResponse getTaskById(Long id, CustomUserDetails actor) {
        Task task = taskRepository.findByIdWithDetails(id)
                .orElseThrow(() -> CrmException.notFound("Task not found with id: " + id));
        assertCanAccessTask(actor, task);
        return taskMapper.toResponse(task);
    }

    @Transactional
    public TaskResponse updateTask(Long id, UpdateTaskRequest request, CustomUserDetails actor, String ipAddress) {
        Task task = taskRepository.findByIdWithDetails(id)
                .orElseThrow(() -> CrmException.notFound("Task not found with id: " + id));
        assertCanAccessTask(actor, task);

        User actorUser = userRepository.findByIdWithDetails(actor.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));

        if (request.getAssigneeId() != null) {
            task.setAssignee(resolveAssignee(request.getAssigneeId(), actor, actorUser));
        }
        task.setTitle(request.getTitle().trim());
        task.setDescription(trimOrNull(request.getDescription()));
        task.setLeadId(request.getLeadId());
        task.setContact(resolveContact(request.getContactId()));
        task.setDealId(request.getDealId());
        task.setPriority(request.getPriority());
        task.setDueDate(request.getDueDate());

        Task saved = taskRepository.save(task);
        auditLogService.log(actorUser, "TASK_UPDATED", "Task", saved.getId(), "{\"title\":\"" + saved.getTitle() + "\"}", ipAddress);

        return taskMapper.toResponse(saved);
    }

    @Transactional
    public TaskResponse assignTask(Long id, Long assigneeId, CustomUserDetails actor, String ipAddress) {
        Task task = taskRepository.findByIdWithDetails(id)
                .orElseThrow(() -> CrmException.notFound("Task not found with id: " + id));
        assertCanAccessTask(actor, task);

        User actorUser = userRepository.findByIdWithDetails(actor.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));
        User newAssignee = resolveAssignee(assigneeId, actor, actorUser);

        task.setAssignee(newAssignee);
        Task saved = taskRepository.save(task);
        notifyTaskAssigned(saved, actorUser);
        auditLogService.log(actorUser, "TASK_ASSIGNED", "Task", saved.getId(), "{\"assigneeId\":" + newAssignee.getId() + "}", ipAddress);

        return taskMapper.toResponse(saved);
    }

    @Transactional
    public TaskResponse updateTaskStatus(Long id, TaskStatusUpdateRequest request, CustomUserDetails actor, String ipAddress) {
        Task task = taskRepository.findByIdWithDetails(id)
                .orElseThrow(() -> CrmException.notFound("Task not found with id: " + id));
        assertCanAccessTask(actor, task);

        taskValidator.validateStatusTransition(task.getStatus(), request.getStatus());

        task.setStatus(request.getStatus());
        if (request.getStatus() == TaskStatus.COMPLETED) {
            task.setCompletedAt(Instant.now());
        }

        Task saved = taskRepository.save(task);
        User actorUser = userRepository.findById(actor.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));
        auditLogService.log(actorUser, "TASK_STATUS_UPDATED", "Task", saved.getId(), "{\"status\":\"" + saved.getStatus() + "\"}", ipAddress);

        return taskMapper.toResponse(saved);
    }

    private User resolveAssignee(Long requestedAssigneeId, CustomUserDetails actor, User actorUser) {
        if (requestedAssigneeId == null) {
            return actorUser;
        }
        if (actor.getRoleName() == RoleName.EMPLOYEE && !requestedAssigneeId.equals(actor.getId())) {
            throw CrmException.forbidden("Employees cannot assign tasks to other users");
        }
        User assignee = taskValidator.validateAssigneeExists(requestedAssigneeId);
        if (actor.getRoleName() != RoleName.SUPER_ADMIN && assignee.getRoleName() == RoleName.SUPER_ADMIN) {
            throw CrmException.forbidden("You cannot assign tasks to a Super Admin");
        }
        if (actor.getRoleName() == RoleName.TEAM_LEAD && !isSelfOrSubordinate(actor.getId(), assignee)) {
            throw CrmException.forbidden("Team Leads can only assign tasks to themselves or their team members");
        }
        return assignee;
    }

    private Contact resolveContact(Long contactId) {
        if (contactId == null) {
            return null;
        }
        return contactRepository.findByIdWithDetails(contactId)
                .orElseThrow(() -> CrmException.notFound("Contact not found with id: " + contactId));
    }

    private void assertCanAccessTask(CustomUserDetails actor, Task task) {
        if (actor.getRoleName() == RoleName.SUPER_ADMIN) {
            return;
        }
        if (task.getAssignee() != null && task.getAssignee().getRoleName() == RoleName.SUPER_ADMIN) {
            throw CrmException.forbidden("Super Admin tasks are restricted to Super Admin");
        }
        if (actor.getRoleName() == RoleName.ADMIN) {
            return;
        }
        if (actor.getRoleName() == RoleName.TEAM_LEAD && isSelfOrSubordinate(actor.getId(), task.getAssignee())) {
            return;
        }
        if (task.getAssignee() != null && actor.getId().equals(task.getAssignee().getId())) {
            return;
        }
        throw CrmException.forbidden("You do not have permission to access this task");
    }

    private boolean isSelfOrSubordinate(Long actorId, User target) {
        if (target == null) return false;
        if (actorId.equals(target.getId())) return true;
        boolean directReport = target.getManager() != null && actorId.equals(target.getManager().getId());
        boolean teamMember = target.getTeam() != null
                && target.getTeam().getTeamLead() != null
                && actorId.equals(target.getTeam().getTeamLead().getId());
        return directReport || teamMember;
    }

    private void notifyTaskAssigned(Task task, User actorUser) {
        if (task.getAssignee() != null && !task.getAssignee().getId().equals(actorUser.getId())) {
            eventPublisher.publishEvent(new CrmNotificationEvent(
                    task.getAssignee().getId(),
                    "Task Assigned",
                    actorUser.getFullName() + " assigned task \"" + task.getTitle() + "\" to you",
                    NotificationType.TASK_ASSIGNED,
                    "Task",
                    task.getId()
            ));
        }
    }

    private String trimOrNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}