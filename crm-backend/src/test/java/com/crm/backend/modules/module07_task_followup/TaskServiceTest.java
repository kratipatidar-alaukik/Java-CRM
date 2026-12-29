package com.crm.backend.modules.module07_task_followup;

import com.crm.backend.common.exception.CrmException;
import com.crm.backend.modules.module01_auth_user_management.entity.Role;
import com.crm.backend.modules.module01_auth_user_management.entity.RoleName;
import com.crm.backend.modules.module01_auth_user_management.entity.User;
import com.crm.backend.modules.module01_auth_user_management.repository.UserRepository;
import com.crm.backend.modules.module01_auth_user_management.service.AuditLogService;
import com.crm.backend.modules.module04_contact_management.repository.ContactRepository;
import com.crm.backend.modules.module07_task_followup.dto.task.CreateTaskRequest;
import com.crm.backend.modules.module07_task_followup.dto.task.TaskResponse;
import com.crm.backend.modules.module07_task_followup.entity.Task;
import com.crm.backend.modules.module07_task_followup.entity.TaskPriority;
import com.crm.backend.modules.module07_task_followup.entity.TaskStatus;
import com.crm.backend.modules.module07_task_followup.mapper.TaskMapper;
import com.crm.backend.modules.module07_task_followup.repository.TaskRepository;
import com.crm.backend.modules.module07_task_followup.service.TaskService;
import com.crm.backend.modules.module07_task_followup.validation.TaskValidator;
import com.crm.backend.security.principal.CustomUserDetails;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TaskServiceTest {

    @Mock private TaskRepository taskRepository;
    @Mock private UserRepository userRepository;
    @Mock private ContactRepository contactRepository;
    @Mock private TaskValidator taskValidator;
    @Spy  private TaskMapper taskMapper = new TaskMapper();
    @Mock private AuditLogService auditLogService;
    @Mock private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private TaskService taskService;

    @Test
    void createTaskDefaultsToPendingAndCreatorAsAssignee() {
        User rep = makeRep(10L, "rep@crm.com");
        CustomUserDetails actor = CustomUserDetails.from(rep);

        CreateTaskRequest req = new CreateTaskRequest();
        req.setTitle("Send contract PDF");
        req.setPriority(TaskPriority.HIGH);
        req.setDueDate(Instant.now().plus(2, ChronoUnit.DAYS));

        when(userRepository.findByIdWithDetails(10L)).thenReturn(Optional.of(rep));
        when(taskRepository.save(any(Task.class))).thenAnswer(inv -> {
            Task t = inv.getArgument(0);
            t.setId(50L);
            return t;
        });

        TaskResponse res = taskService.createTask(req, actor, "127.0.0.1");

        assertEquals(50L, res.getId());
        assertEquals(TaskStatus.PENDING, res.getStatus());
        assertEquals(10L, res.getAssigneeId());
    }

    @Test
    void employeeCannotAssignTaskToAnotherUser() {
        User rep = makeRep(10L, "rep@crm.com");
        CustomUserDetails actor = CustomUserDetails.from(rep);

        CreateTaskRequest req = new CreateTaskRequest();
        req.setTitle("Call client");
        req.setAssigneeId(99L);
        req.setDueDate(Instant.now().plus(1, ChronoUnit.DAYS));

        when(userRepository.findByIdWithDetails(10L)).thenReturn(Optional.of(rep));

        CrmException ex = assertThrows(
                CrmException.class,
                () -> taskService.createTask(req, actor, "127.0.0.1")
        );
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
    }

    private User makeRep(Long id, String email) {
        Role role = new Role();
        role.setId(4L);
        role.setName(RoleName.EMPLOYEE);
        role.setHierarchyLevel(4);
        role.setPermissions(Set.of());

        User user = new User();
        user.setId(id);
        user.setFirstName("Sales");
        user.setLastName("Rep");
        user.setEmail(email);
        user.setPasswordHash("hashed");
        user.setRole(role);
        user.setIsActive(true);
        user.setTokenVersion(0);
        return user;
    }
}