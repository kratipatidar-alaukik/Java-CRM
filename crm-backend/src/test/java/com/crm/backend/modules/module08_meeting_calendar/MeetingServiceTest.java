package com.crm.backend.modules.module08_meeting_calendar;

import com.crm.backend.common.exception.CrmException;
import com.crm.backend.modules.module01_auth_user_management.entity.Role;
import com.crm.backend.modules.module01_auth_user_management.entity.RoleName;
import com.crm.backend.modules.module01_auth_user_management.entity.User;
import com.crm.backend.modules.module01_auth_user_management.repository.UserRepository;
import com.crm.backend.modules.module01_auth_user_management.service.AuditLogService;
import com.crm.backend.modules.module04_contact_management.repository.ContactRepository;
import com.crm.backend.modules.module08_meeting_calendar.dto.CreateMeetingRequest;
import com.crm.backend.modules.module08_meeting_calendar.dto.MeetingParticipantRequest;
import com.crm.backend.modules.module08_meeting_calendar.dto.MeetingResponse;
import com.crm.backend.modules.module08_meeting_calendar.dto.MeetingStatusUpdateRequest;
import com.crm.backend.modules.module08_meeting_calendar.entity.Meeting;
import com.crm.backend.modules.module08_meeting_calendar.entity.MeetingStatus;
import com.crm.backend.modules.module08_meeting_calendar.entity.MeetingType;
import com.crm.backend.modules.module08_meeting_calendar.mapper.MeetingMapper;
import com.crm.backend.modules.module08_meeting_calendar.repository.MeetingParticipantRepository;
import com.crm.backend.modules.module08_meeting_calendar.repository.MeetingRepository;
import com.crm.backend.modules.module08_meeting_calendar.service.MeetingService;
import com.crm.backend.modules.module08_meeting_calendar.validation.MeetingValidator;
import com.crm.backend.security.principal.CustomUserDetails;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MeetingServiceTest {

    @Mock
    private MeetingRepository meetingRepository;
    @Mock
    private MeetingParticipantRepository participantRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private ContactRepository contactRepository;
    @Mock
    private AuditLogService auditLogService;
    @Mock
    private ApplicationEventPublisher eventPublisher;

    private MeetingService meetingService;

    private User employeeUser;
    private CustomUserDetails employeePrincipal;

    @BeforeEach
    void setUp() {
        meetingService = new MeetingService(
                meetingRepository,
                participantRepository,
                userRepository,
                contactRepository,
                new MeetingMapper(),
                new MeetingValidator(),
                auditLogService,
                eventPublisher
        );

        Role employeeRole = new Role();
        employeeRole.setName(RoleName.EMPLOYEE);
        employeeRole.setHierarchyLevel(1);

        employeeUser = new User();
        employeeUser.setId(10L);
        employeeUser.setFirstName("Riya");
        employeeUser.setLastName("Sharma");
        employeeUser.setEmail("riya@crm.com");
        employeeUser.setPasswordHash("hashed");
        employeeUser.setRole(employeeRole);
        employeeUser.setIsActive(true);
        employeeUser.setTokenVersion(0);

        employeePrincipal = CustomUserDetails.from(employeeUser);
    }

    @Test
    void createMeeting_succeedsWithParticipantAndDefaultsOrganizer() {
        Instant start = Instant.now().plus(2, ChronoUnit.HOURS);
        Instant end = start.plus(1, ChronoUnit.HOURS);

        MeetingParticipantRequest guest = new MeetingParticipantRequest();
        guest.setExternalEmail("client@acme.com");
        guest.setExternalName("Acme Client");

        CreateMeetingRequest req = new CreateMeetingRequest();
        req.setTitle("Product Demo");
        req.setMeetingType(MeetingType.DEMO);
        req.setStartTime(start);
        req.setEndTime(end);
        req.setMeetingLink("https://meet.google.com/demo-123");
        req.setParticipants(List.of(guest));

        when(userRepository.findByIdWithDetails(10L)).thenReturn(Optional.of(employeeUser));
        when(meetingRepository.save(any(Meeting.class))).thenAnswer(inv -> {
            Meeting m = inv.getArgument(0);
            m.setId(501L);
            return m;
        });

        MeetingResponse res = meetingService.createMeeting(req, employeePrincipal, "127.0.0.1");

        assertNotNull(res);
        assertEquals(501L, res.getId());
        assertEquals(MeetingStatus.SCHEDULED, res.getStatus());
        assertEquals(10L, res.getOrganizerId());
        assertEquals(1, res.getParticipants().size());
        assertEquals("client@acme.com", res.getParticipants().get(0).getExternalEmail());
        verify(auditLogService).log(any(), any(), any(), any(), any(), any());
        verify(eventPublisher).publishEvent(any(com.crm.backend.integration.email.MeetingInvitationEvent.class));
    }

    @Test
    void createMeeting_throwsWhenEndTimeBeforeStartTime() {
        Instant start = Instant.now().plus(2, ChronoUnit.HOURS);
        CreateMeetingRequest req = new CreateMeetingRequest();
        req.setTitle("Invalid Slot");
        req.setStartTime(start);
        req.setEndTime(start.minus(30, ChronoUnit.MINUTES));

        assertThrows(CrmException.class, () -> meetingService.createMeeting(req, employeePrincipal, "127.0.0.1"));
    }

    @Test
    void createMeeting_throwsForbiddenWhenEmployeeAssignsAnotherOrganizer() {
        Instant start = Instant.now().plus(2, ChronoUnit.HOURS);
        CreateMeetingRequest req = new CreateMeetingRequest();
        req.setTitle("Team Sync");
        req.setStartTime(start);
        req.setEndTime(start.plus(1, ChronoUnit.HOURS));
        req.setOrganizerId(99L);

        when(userRepository.findByIdWithDetails(10L)).thenReturn(Optional.of(employeeUser));

        assertThrows(CrmException.class, () -> meetingService.createMeeting(req, employeePrincipal, "127.0.0.1"));
    }

    @Test
    void updateMeetingStatus_marksCompletedWithOutcomeNotes() {
        Meeting existing = new Meeting();
        existing.setId(200L);
        existing.setTitle("Discovery Call");
        existing.setStatus(MeetingStatus.SCHEDULED);
        existing.setMeetingType(MeetingType.DISCOVERY);
        existing.setOrganizer(employeeUser);
        existing.setStartTime(Instant.now());
        existing.setEndTime(Instant.now().plus(30, ChronoUnit.MINUTES));

        MeetingStatusUpdateRequest req = new MeetingStatusUpdateRequest();
        req.setStatus(MeetingStatus.COMPLETED);
        req.setOutcomeNotes("Client agreed to next proposal review.");

        when(meetingRepository.findByIdWithDetails(200L)).thenReturn(Optional.of(existing));
        when(meetingRepository.save(any(Meeting.class))).thenAnswer(inv -> inv.getArgument(0));
        when(userRepository.findById(10L)).thenReturn(Optional.of(employeeUser));

        MeetingResponse res = meetingService.updateMeetingStatus(200L, req, employeePrincipal, "127.0.0.1");

        assertEquals(MeetingStatus.COMPLETED, res.getStatus());
        assertEquals("Client agreed to next proposal review.", res.getOutcomeNotes());
    }
}