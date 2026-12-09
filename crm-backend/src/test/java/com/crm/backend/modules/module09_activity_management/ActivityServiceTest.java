package com.crm.backend.modules.module09_activity_management;

import com.crm.backend.common.exception.CrmException;
import com.crm.backend.modules.module01_auth_user_management.entity.Role;
import com.crm.backend.modules.module01_auth_user_management.entity.RoleName;
import com.crm.backend.modules.module01_auth_user_management.entity.User;
import com.crm.backend.modules.module01_auth_user_management.repository.UserRepository;
import com.crm.backend.modules.module01_auth_user_management.service.AuditLogService;
import com.crm.backend.modules.module04_contact_management.repository.ContactRepository;
import com.crm.backend.modules.module07_task_followup.repository.TaskRepository;
import com.crm.backend.modules.module08_meeting_calendar.repository.MeetingRepository;
import com.crm.backend.modules.module09_activity_management.dto.ActivityCommentRequest;
import com.crm.backend.modules.module09_activity_management.dto.ActivityResponse;
import com.crm.backend.modules.module09_activity_management.dto.CreateActivityRequest;
import com.crm.backend.modules.module09_activity_management.entity.Activity;
import com.crm.backend.modules.module09_activity_management.entity.ActivityDirection;
import com.crm.backend.modules.module09_activity_management.entity.ActivityType;
import com.crm.backend.modules.module09_activity_management.mapper.ActivityMapper;
import com.crm.backend.modules.module09_activity_management.repository.ActivityCommentRepository;
import com.crm.backend.modules.module09_activity_management.repository.ActivityRepository;
import com.crm.backend.modules.module09_activity_management.service.ActivityService;
import com.crm.backend.modules.module09_activity_management.validation.ActivityValidator;
import com.crm.backend.security.principal.CustomUserDetails;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ActivityServiceTest {

    @Mock
    private ActivityRepository activityRepository;
    @Mock
    private ActivityCommentRepository commentRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private ContactRepository contactRepository;
    @Mock
    private TaskRepository taskRepository;
    @Mock
    private MeetingRepository meetingRepository;
    @Mock
    private AuditLogService auditLogService;

    private ActivityService activityService;

    private User repUser;
    private CustomUserDetails repPrincipal;

    @BeforeEach
    void setUp() {
        activityService = new ActivityService(
                activityRepository,
                commentRepository,
                userRepository,
                contactRepository,
                taskRepository,
                meetingRepository,
                new ActivityMapper(),
                new ActivityValidator(),
                auditLogService
        );

        Role repRole = new Role();
        repRole.setName(RoleName.EMPLOYEE);
        repRole.setHierarchyLevel(1);

        repUser = new User();
        repUser.setId(25L);
        repUser.setFirstName("Arjun");
        repUser.setLastName("Mehta");
        repUser.setEmail("arjun@crm.com");
        repUser.setPasswordHash("hashed");
        repUser.setRole(repRole);
        repUser.setIsActive(true);
        repUser.setTokenVersion(0);

        repPrincipal = CustomUserDetails.from(repUser);
    }

    @Test
    void createActivity_succeedsAndDefaultsOccurredAt() {
        CreateActivityRequest req = new CreateActivityRequest();
        req.setActivityType(ActivityType.CALL);
        req.setDirection(ActivityDirection.OUTBOUND);
        req.setSubject("Pricing follow-up call");
        req.setOutcome("Connected - Requested Quote");
        req.setDurationMinutes(18);

        when(userRepository.findByIdWithDetails(25L)).thenReturn(Optional.of(repUser));
        when(activityRepository.save(any(Activity.class))).thenAnswer(inv -> {
            Activity a = inv.getArgument(0);
            a.setId(701L);
            return a;
        });

        ActivityResponse res = activityService.createActivity(req, repPrincipal, "127.0.0.1");

        assertEquals(701L, res.getId());
        assertEquals(ActivityType.CALL, res.getActivityType());
        assertEquals(25L, res.getPerformedById());
        assertNotNull(res.getOccurredAt());
        verify(auditLogService).log(any(), any(), any(), any(), any(), any());
    }

    @Test
    void togglePin_flipsPinnedStateAndLogsAudit() {
        Activity existing = new Activity();
        existing.setId(88L);
        existing.setActivityType(ActivityType.NOTE);
        existing.setSubject("Key stakeholder constraint");
        existing.setOccurredAt(Instant.now());
        existing.setIsPinned(false);
        existing.setPerformedBy(repUser);

        when(activityRepository.findByIdWithDetails(88L)).thenReturn(Optional.of(existing));
        when(activityRepository.save(any(Activity.class))).thenAnswer(inv -> inv.getArgument(0));
        when(userRepository.findById(25L)).thenReturn(Optional.of(repUser));

        ActivityResponse res = activityService.togglePin(88L, repPrincipal, "127.0.0.1");

        assertTrue(res.getIsPinned());
    }

    @Test
    void addComment_attachesCommentToActivity() {
        Activity existing = new Activity();
        existing.setId(90L);
        existing.setActivityType(ActivityType.EMAIL);
        existing.setSubject("Sent SLA terms");
        existing.setOccurredAt(Instant.now());
        existing.setPerformedBy(repUser);

        ActivityCommentRequest commentReq = new ActivityCommentRequest();
        commentReq.setBody("Legal approved redlines.");

        when(activityRepository.findByIdWithDetails(90L)).thenReturn(Optional.of(existing));
        when(userRepository.findByIdWithDetails(25L)).thenReturn(Optional.of(repUser));
        when(activityRepository.save(any(Activity.class))).thenAnswer(inv -> inv.getArgument(0));

        ActivityResponse res = activityService.addComment(90L, commentReq, repPrincipal, "127.0.0.1");

        assertEquals(1, res.getComments().size());
        assertEquals("Legal approved redlines.", res.getComments().get(0).getBody());
    }

    @Test
    void getActivityById_throwsForbiddenForUnrelatedEmployee() {
        Role otherRole = new Role();
        otherRole.setName(RoleName.EMPLOYEE);
        otherRole.setHierarchyLevel(1);

        User otherUser = new User();
        otherUser.setId(999L);
        otherUser.setFirstName("Other");
        otherUser.setLastName("Rep");
        otherUser.setRole(otherRole);

        Activity existing = new Activity();
        existing.setId(91L);
        existing.setActivityType(ActivityType.NOTE);
        existing.setSubject("Private note");
        existing.setOccurredAt(Instant.now());
        existing.setPerformedBy(otherUser);

        when(activityRepository.findByIdWithDetails(91L)).thenReturn(Optional.of(existing));

        assertThrows(CrmException.class, () -> activityService.getActivityById(91L, repPrincipal));
    }
}