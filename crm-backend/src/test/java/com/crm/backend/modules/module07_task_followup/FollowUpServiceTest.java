package com.crm.backend.modules.module07_task_followup;

import com.crm.backend.modules.module01_auth_user_management.entity.Role;
import com.crm.backend.modules.module01_auth_user_management.entity.RoleName;
import com.crm.backend.modules.module01_auth_user_management.entity.User;
import com.crm.backend.modules.module01_auth_user_management.repository.UserRepository;
import com.crm.backend.modules.module01_auth_user_management.service.AuditLogService;
import com.crm.backend.modules.module04_contact_management.repository.ContactRepository;
import com.crm.backend.modules.module07_task_followup.dto.followup.FollowUpRequest;
import com.crm.backend.modules.module07_task_followup.dto.followup.FollowUpResponse;
import com.crm.backend.modules.module07_task_followup.entity.FollowUp;
import com.crm.backend.modules.module07_task_followup.entity.FollowUpType;
import com.crm.backend.modules.module07_task_followup.mapper.FollowUpMapper;
import com.crm.backend.modules.module07_task_followup.repository.FollowUpRepository;
import com.crm.backend.modules.module07_task_followup.service.FollowUpService;
import com.crm.backend.security.principal.CustomUserDetails;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FollowUpServiceTest {

    @Mock private FollowUpRepository followUpRepository;
    @Mock private UserRepository userRepository;
    @Mock private ContactRepository contactRepository;
    @Spy  private FollowUpMapper followUpMapper = new FollowUpMapper();
    @Mock private AuditLogService auditLogService;
    @Mock private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private FollowUpService followUpService;

    @Test
    void createAndCompleteFollowUpSucceeds() {
        Role role = new Role();
        role.setId(4L);
        role.setName(RoleName.EMPLOYEE);
        role.setHierarchyLevel(4);
        role.setPermissions(Set.of());

        User rep = new User();
        rep.setId(10L);
        rep.setFirstName("Sales");
        rep.setLastName("Rep");
        rep.setEmail("rep@crm.com");
        rep.setPasswordHash("hashed");
        rep.setRole(role);
        rep.setIsActive(true);
        rep.setTokenVersion(0);

        CustomUserDetails actor = CustomUserDetails.from(rep);

        FollowUpRequest req = new FollowUpRequest();
        req.setType(FollowUpType.CALL);
        req.setNotes("Check pricing feedback");
        req.setScheduledAt(Instant.now().plus(3, ChronoUnit.HOURS));

        when(userRepository.findByIdWithDetails(10L)).thenReturn(Optional.of(rep));
        when(followUpRepository.save(any(FollowUp.class))).thenAnswer(inv -> {
            FollowUp f = inv.getArgument(0);
            f.setId(20L);
            return f;
        });

        FollowUpResponse created = followUpService.createFollowUp(req, actor, "127.0.0.1");
        assertEquals(20L, created.getId());
        assertEquals(FollowUpType.CALL, created.getType());

        FollowUp stored = new FollowUp();
        stored.setId(20L);
        stored.setType(FollowUpType.CALL);
        stored.setAssignedTo(rep);
        stored.setCreatedBy(rep);
        stored.setScheduledAt(req.getScheduledAt());

        when(followUpRepository.findByIdWithDetails(20L)).thenReturn(Optional.of(stored));
        when(userRepository.findById(10L)).thenReturn(Optional.of(rep));

        FollowUpResponse completed = followUpService.completeFollowUp(20L, actor, "127.0.0.1");
        assertNotNull(completed.getCompletedAt());
    }
}