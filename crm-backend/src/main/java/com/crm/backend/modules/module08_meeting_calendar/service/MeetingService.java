package com.crm.backend.modules.module08_meeting_calendar.service;

import com.crm.backend.common.dto.PagedResponse;
import com.crm.backend.common.exception.CrmException;
import com.crm.backend.modules.module01_auth_user_management.entity.RoleName;
import com.crm.backend.modules.module01_auth_user_management.entity.User;
import com.crm.backend.modules.module01_auth_user_management.repository.UserRepository;
import com.crm.backend.modules.module01_auth_user_management.service.AuditLogService;
import com.crm.backend.modules.module04_contact_management.entity.Contact;
import com.crm.backend.modules.module04_contact_management.repository.ContactRepository;
import com.crm.backend.modules.module08_meeting_calendar.dto.CreateMeetingRequest;
import com.crm.backend.modules.module08_meeting_calendar.dto.MeetingParticipantRequest;
import com.crm.backend.modules.module08_meeting_calendar.dto.MeetingResponse;
import com.crm.backend.modules.module08_meeting_calendar.dto.MeetingStatusUpdateRequest;
import com.crm.backend.modules.module08_meeting_calendar.dto.MeetingSummaryResponse;
import com.crm.backend.modules.module08_meeting_calendar.dto.ParticipantRsvpRequest;
import com.crm.backend.modules.module08_meeting_calendar.dto.UpdateMeetingRequest;
import com.crm.backend.modules.module08_meeting_calendar.entity.Meeting;
import com.crm.backend.modules.module08_meeting_calendar.entity.MeetingParticipant;
import com.crm.backend.modules.module08_meeting_calendar.entity.MeetingStatus;
import com.crm.backend.modules.module08_meeting_calendar.entity.MeetingType;
import com.crm.backend.modules.module08_meeting_calendar.entity.ParticipantStatus;
import com.crm.backend.modules.module08_meeting_calendar.mapper.MeetingMapper;
import com.crm.backend.modules.module08_meeting_calendar.repository.MeetingParticipantRepository;
import com.crm.backend.modules.module08_meeting_calendar.repository.MeetingRepository;
import com.crm.backend.modules.module08_meeting_calendar.validation.MeetingValidator;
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
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class MeetingService {

    private final MeetingRepository meetingRepository;
    private final MeetingParticipantRepository participantRepository;
    private final UserRepository userRepository;
    private final ContactRepository contactRepository;
    private final MeetingMapper meetingMapper;
    private final MeetingValidator meetingValidator;
    private final AuditLogService auditLogService;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public MeetingResponse createMeeting(CreateMeetingRequest request, CustomUserDetails actor, String ipAddress) {
        meetingValidator.validateTimeRange(request.getStartTime(), request.getEndTime());
        meetingValidator.validateParticipants(request.getParticipants());

        User actorUser = userRepository.findByIdWithDetails(actor.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));

        User organizer = resolveOrganizer(request.getOrganizerId(), actor, actorUser);
        Contact contact = resolveContact(request.getContactId());

        Meeting meeting = new Meeting();
        meeting.setTitle(request.getTitle().trim());
        meeting.setDescription(trimOrNull(request.getDescription()));
        meeting.setMeetingType(request.getMeetingType() != null ? request.getMeetingType() : MeetingType.VIDEO_CALL);
        meeting.setStatus(MeetingStatus.SCHEDULED);
        meeting.setStartTime(request.getStartTime());
        meeting.setEndTime(request.getEndTime());
        meeting.setLocation(trimOrNull(request.getLocation()));
        meeting.setMeetingLink(trimOrNull(request.getMeetingLink()));
        meeting.setAgenda(trimOrNull(request.getAgenda()));
        meeting.setReminderMinutesBefore(request.getReminderMinutesBefore() != null ? request.getReminderMinutesBefore() : 15);
        meeting.setReminderSent(false);
        meeting.setOrganizer(organizer);
        meeting.setContact(contact);
        meeting.setLeadId(request.getLeadId());
        meeting.setDealId(request.getDealId());

        attachParticipants(meeting, request.getParticipants(), Map.of());

        Meeting saved = meetingRepository.save(meeting);
        notifyMeetingUsers(saved, actorUser, "Meeting Scheduled", " scheduled a meeting: ");
        auditLogService.log(
                actorUser,
                "MEETING_CREATED",
                "Meeting",
                saved.getId(),
                "{\"title\":\"" + escapeJson(saved.getTitle()) + "\"}",
                ipAddress
        );

        return meetingMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public PagedResponse<MeetingResponse> listMeetings(
            String search,
            MeetingStatus status,
            MeetingType meetingType,
            Long contactId,
            Long leadId,
            Long dealId,
            Instant fromDate,
            Instant toDate,
            Pageable pageable,
            CustomUserDetails actor
    ) {
        Long userScopeId = actor.getRoleName() == RoleName.EMPLOYEE ? actor.getId() : null;
        Long teamLeadScopeId = actor.getRoleName() == RoleName.TEAM_LEAD ? actor.getId() : null;

        Page<MeetingResponse> page = meetingRepository.searchMeetings(
                trimOrNull(search),
                status,
                meetingType,
                contactId,
                leadId,
                dealId,
                fromDate,
                toDate,
                userScopeId,
                teamLeadScopeId,
                pageable
        ).map(meetingMapper::toResponse);

        return PagedResponse.from(page);
    }

    @Transactional(readOnly = true)
    public MeetingResponse getMeetingById(Long id, CustomUserDetails actor) {
        Meeting meeting = meetingRepository.findByIdWithDetails(id)
                .orElseThrow(() -> CrmException.notFound("Meeting not found with id: " + id));
        assertCanView(actor, meeting);
        return meetingMapper.toResponse(meeting);
    }

    @Transactional
    public MeetingResponse updateMeeting(Long id, UpdateMeetingRequest request, CustomUserDetails actor, String ipAddress) {
        Meeting meeting = meetingRepository.findByIdWithDetails(id)
                .orElseThrow(() -> CrmException.notFound("Meeting not found with id: " + id));

        assertCanModify(actor, meeting);
        meetingValidator.validateTimeRange(request.getStartTime(), request.getEndTime());
        meetingValidator.validateStatusTransition(meeting.getStatus(), request.getStatus());
        meetingValidator.validateParticipants(request.getParticipants());

        User actorUser = userRepository.findByIdWithDetails(actor.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));

        if (request.getOrganizerId() != null && !request.getOrganizerId().equals(meeting.getOrganizer().getId())) {
            User newOrganizer = resolveOrganizer(request.getOrganizerId(), actor, actorUser);
            meeting.setOrganizer(newOrganizer);
        }

        meeting.setTitle(request.getTitle().trim());
        meeting.setDescription(trimOrNull(request.getDescription()));
        meeting.setMeetingType(request.getMeetingType());
        meeting.setStatus(request.getStatus());
        if (!request.getStartTime().equals(meeting.getStartTime())) {
            meeting.setReminderSent(false);
        }
        meeting.setStartTime(request.getStartTime());
        meeting.setEndTime(request.getEndTime());
        meeting.setLocation(trimOrNull(request.getLocation()));
        meeting.setMeetingLink(trimOrNull(request.getMeetingLink()));
        meeting.setAgenda(trimOrNull(request.getAgenda()));
        meeting.setOutcomeNotes(trimOrNull(request.getOutcomeNotes()));
        meeting.setReminderMinutesBefore(request.getReminderMinutesBefore() != null ? request.getReminderMinutesBefore() : 15);
        meeting.setContact(resolveContact(request.getContactId()));
        meeting.setLeadId(request.getLeadId());
        meeting.setDealId(request.getDealId());

        if (request.getParticipants() != null) {
            Map<String, ParticipantStatus> existingRsvpMap = buildExistingRsvpMap(meeting);
            meeting.clearParticipants();
            attachParticipants(meeting, request.getParticipants(), existingRsvpMap);
        }

        Meeting saved = meetingRepository.save(meeting);
        notifyMeetingUsers(saved, actorUser, "Meeting Updated", " updated meeting: ");
        auditLogService.log(
                actorUser,
                "MEETING_UPDATED",
                "Meeting",
                saved.getId(),
                "{\"status\":\"" + saved.getStatus() + "\"}",
                ipAddress
        );

        return meetingMapper.toResponse(saved);
    }

    @Transactional
    public MeetingResponse updateMeetingStatus(
            Long id,
            MeetingStatusUpdateRequest request,
            CustomUserDetails actor,
            String ipAddress
    ) {
        Meeting meeting = meetingRepository.findByIdWithDetails(id)
                .orElseThrow(() -> CrmException.notFound("Meeting not found with id: " + id));

        assertCanModify(actor, meeting);
        meetingValidator.validateStatusTransition(meeting.getStatus(), request.getStatus());

        meeting.setStatus(request.getStatus());
        if (request.getOutcomeNotes() != null) {
            meeting.setOutcomeNotes(trimOrNull(request.getOutcomeNotes()));
        }

        Meeting saved = meetingRepository.save(meeting);
        User actorUser = userRepository.findById(actor.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));
        auditLogService.log(
                actorUser,
                "MEETING_STATUS_UPDATED",
                "Meeting",
                saved.getId(),
                "{\"status\":\"" + saved.getStatus() + "\"}",
                ipAddress
        );

        return meetingMapper.toResponse(saved);
    }

    @Transactional
    public MeetingResponse updateParticipantRsvp(
            Long meetingId,
            Long participantId,
            ParticipantRsvpRequest request,
            CustomUserDetails actor,
            String ipAddress
    ) {
        Meeting meeting = meetingRepository.findByIdWithDetails(meetingId)
                .orElseThrow(() -> CrmException.notFound("Meeting not found with id: " + meetingId));

        MeetingParticipant participant = participantRepository.findByIdAndMeetingId(participantId, meetingId)
                .orElseThrow(() -> CrmException.notFound("Meeting participant not found"));

        boolean isSelfParticipant = participant.getUser() != null
                && actor.getId().equals(participant.getUser().getId());
        if (!isSelfParticipant) {
            assertCanModify(actor, meeting);
        }

        participant.setRsvpStatus(request.getRsvpStatus());
        participantRepository.save(participant);

        User actorUser = userRepository.findById(actor.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));
        auditLogService.log(
                actorUser,
                "MEETING_RSVP_UPDATED",
                "Meeting",
                meetingId,
                "{\"participantId\":" + participantId + ",\"rsvp\":\"" + request.getRsvpStatus() + "\"}",
                ipAddress
        );

        Meeting refreshed = meetingRepository.findByIdWithDetails(meetingId)
                .orElseThrow(() -> CrmException.notFound("Meeting not found with id: " + meetingId));
        return meetingMapper.toResponse(refreshed);
    }

    @Transactional
    public void deleteMeeting(Long id, CustomUserDetails actor, String ipAddress) {
        Meeting meeting = meetingRepository.findByIdWithDetails(id)
                .orElseThrow(() -> CrmException.notFound("Meeting not found with id: " + id));

        assertCanModify(actor, meeting);

        User actorUser = userRepository.findById(actor.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));
        meetingRepository.delete(meeting);

        auditLogService.log(
                actorUser,
                "MEETING_DELETED",
                "Meeting",
                id,
                "{\"title\":\"" + escapeJson(meeting.getTitle()) + "\"}",
                ipAddress
        );
    }

    @Transactional(readOnly = true)
    public List<MeetingResponse> checkConflicts(
            Instant startTime,
            Instant endTime,
            Long organizerId,
            Long excludeMeetingId,
            CustomUserDetails actor
    ) {
        meetingValidator.validateTimeRange(startTime, endTime);
        Long targetOrganizerId = organizerId != null ? organizerId : actor.getId();
        return meetingRepository.findOverlappingOrganizerMeetings(
                        targetOrganizerId,
                        startTime,
                        endTime,
                        excludeMeetingId
                ).stream()
                .map(meetingMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public MeetingSummaryResponse getSummary(CustomUserDetails actor) {
        Instant todayStart = LocalDate.now(ZoneOffset.UTC).atStartOfDay().toInstant(ZoneOffset.UTC);
        Instant todayEnd = todayStart.plusSeconds(86400);

        Long userScopeId = actor.getRoleName() == RoleName.EMPLOYEE ? actor.getId() : null;
        Long teamLeadScopeId = actor.getRoleName() == RoleName.TEAM_LEAD ? actor.getId() : null;

        Object[] raw = meetingRepository.getSummaryCounts(todayStart, todayEnd, userScopeId, teamLeadScopeId);
        Object[] counts = (raw != null && raw.length == 1 && raw[0] instanceof Object[])
                ? (Object[]) raw[0]
                : raw;

        return MeetingSummaryResponse.builder()
                .totalMeetings(toLong(counts, 0))
                .todayMeetings(toLong(counts, 1))
                .scheduledMeetings(toLong(counts, 2))
                .completedMeetings(toLong(counts, 3))
                .cancelledMeetings(toLong(counts, 4))
                .build();
    }

    private User resolveOrganizer(Long organizerId, CustomUserDetails actor, User actorUser) {
        if (organizerId == null || organizerId.equals(actor.getId())) {
            return actorUser;
        }
        if (actor.getRoleName() == RoleName.EMPLOYEE) {
            throw CrmException.forbidden("Employees cannot schedule meetings for other organizers");
        }
        return userRepository.findByIdWithDetails(organizerId)
                .orElseThrow(() -> CrmException.notFound("Organizer user not found"));
    }

    private Contact resolveContact(Long contactId) {
        if (contactId == null) {
            return null;
        }
        return contactRepository.findByIdWithDetails(contactId)
                .orElseThrow(() -> CrmException.notFound("Contact not found"));
    }

    private void attachParticipants(
            Meeting meeting,
            List<MeetingParticipantRequest> requests,
            Map<String, ParticipantStatus> existingRsvpMap
    ) {
        if (requests == null || requests.isEmpty()) {
            return;
        }
        for (MeetingParticipantRequest req : requests) {
            MeetingParticipant participant = new MeetingParticipant();
            if (req.getUserId() != null) {
                User user = userRepository.findById(req.getUserId())
                        .orElseThrow(() -> CrmException.notFound("Participant user not found: " + req.getUserId()));
                participant.setUser(user);
            }
            if (req.getContactId() != null) {
                Contact contact = contactRepository.findById(req.getContactId())
                        .orElseThrow(() -> CrmException.notFound("Participant contact not found: " + req.getContactId()));
                participant.setContact(contact);
            }
            participant.setExternalEmail(trimOrNull(req.getExternalEmail()));
            participant.setExternalName(trimOrNull(req.getExternalName()));
            participant.setIsRequired(req.getIsRequired() != null ? req.getIsRequired() : true);

            ParticipantStatus previousStatus = existingRsvpMap.get(participantKey(req.getUserId(), req.getContactId(), req.getExternalEmail()));
            participant.setRsvpStatus(previousStatus != null ? previousStatus : ParticipantStatus.INVITED);

            meeting.addParticipant(participant);
        }
    }

    private void notifyMeetingUsers(Meeting meeting, User actorUser, String title, String verb) {
        Set<Long> recipients = new LinkedHashSet<>();
        if (meeting.getOrganizer() != null && !meeting.getOrganizer().getId().equals(actorUser.getId())) {
            recipients.add(meeting.getOrganizer().getId());
        }
        if (meeting.getParticipants() != null) {
            for (MeetingParticipant p : meeting.getParticipants()) {
                if (p.getUser() != null && !p.getUser().getId().equals(actorUser.getId())) {
                    recipients.add(p.getUser().getId());
                }
            }
        }
        String message = actorUser.getFullName() + verb + meeting.getTitle();
        for (Long userId : recipients) {
            eventPublisher.publishEvent(new CrmNotificationEvent(
                    userId,
                    title,
                    message,
                    NotificationType.MEETING_REMINDER,
                    "Meeting",
                    meeting.getId()
            ));
        }
    }

    private Map<String, ParticipantStatus> buildExistingRsvpMap(Meeting meeting) {
        Map<String, ParticipantStatus> map = new HashMap<>();
        if (meeting.getParticipants() == null) {
            return map;
        }
        for (MeetingParticipant p : meeting.getParticipants()) {
            Long uid = p.getUser() != null ? p.getUser().getId() : null;
            Long cid = p.getContact() != null ? p.getContact().getId() : null;
            map.put(participantKey(uid, cid, p.getExternalEmail()), p.getRsvpStatus());
        }
        return map;
    }

    private String participantKey(Long userId, Long contactId, String externalEmail) {
        if (userId != null) return "U:" + userId;
        if (contactId != null) return "C:" + contactId;
        return "E:" + (externalEmail != null ? externalEmail.trim().toLowerCase() : "");
    }

    private void assertCanView(CustomUserDetails actor, Meeting meeting) {
        if (canManageByHierarchy(actor, meeting)) {
            return;
        }
        boolean isParticipant = meeting.getParticipants() != null && meeting.getParticipants().stream()
                .anyMatch(p -> p.getUser() != null && actor.getId().equals(p.getUser().getId()));
        if (isParticipant) {
            return;
        }
        throw CrmException.forbidden("You do not have permission to view this meeting");
    }

    private void assertCanModify(CustomUserDetails actor, Meeting meeting) {
        if (canManageByHierarchy(actor, meeting)) {
            return;
        }
        throw CrmException.forbidden("You do not have permission to modify this meeting");
    }

    private boolean canManageByHierarchy(CustomUserDetails actor, Meeting meeting) {
        if (actor.getRoleName() == RoleName.SUPER_ADMIN || actor.getRoleName() == RoleName.ADMIN) {
            return true;
        }
        User organizer = meeting.getOrganizer();
        if (organizer != null && actor.getId().equals(organizer.getId())) {
            return true;
        }
        if (actor.getRoleName() == RoleName.TEAM_LEAD && organizer != null) {
            boolean direct = organizer.getManager() != null && actor.getId().equals(organizer.getManager().getId());
            boolean team = organizer.getTeam() != null && organizer.getTeam().getTeamLead() != null
                    && actor.getId().equals(organizer.getTeam().getTeamLead().getId());
            return direct || team;
        }
        return false;
    }

    private long toLong(Object[] counts, int index) {
        if (counts == null || index >= counts.length || counts[index] == null) {
            return 0L;
        }
        return ((Number) counts[index]).longValue();
    }

    private String trimOrNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }

    private String escapeJson(String value) {
        return value == null ? "" : value.replace("\"", "\\\"");
    }
}