package com.crm.backend.modules.module08_meeting_calendar.service;

import com.crm.backend.modules.module01_auth_user_management.entity.RoleName;
import com.crm.backend.modules.module07_task_followup.entity.FollowUp;
import com.crm.backend.modules.module07_task_followup.entity.Task;
import com.crm.backend.modules.module07_task_followup.repository.FollowUpRepository;
import com.crm.backend.modules.module07_task_followup.repository.TaskRepository;
import com.crm.backend.modules.module08_meeting_calendar.dto.CalendarEventResponse;
import com.crm.backend.modules.module08_meeting_calendar.mapper.MeetingMapper;
import com.crm.backend.modules.module08_meeting_calendar.repository.MeetingRepository;
import com.crm.backend.modules.module08_meeting_calendar.validation.MeetingValidator;
import com.crm.backend.security.principal.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CalendarService {

    private final MeetingRepository meetingRepository;
    private final TaskRepository taskRepository;
    private final FollowUpRepository followUpRepository;
    private final MeetingMapper meetingMapper;
    private final MeetingValidator meetingValidator;

    @Transactional(readOnly = true)
    public List<CalendarEventResponse> getCalendarEvents(
            Instant fromDate,
            Instant toDate,
            boolean includeTasks,
            boolean includeFollowUps,
            CustomUserDetails actor
    ) {
        meetingValidator.validateTimeRange(fromDate, toDate);

        Long userScopeId = actor.getRoleName() == RoleName.EMPLOYEE ? actor.getId() : null;
        Long teamLeadScopeId = actor.getRoleName() == RoleName.TEAM_LEAD ? actor.getId() : null;

        List<CalendarEventResponse> events = new ArrayList<>();

        meetingRepository.findForCalendarRange(fromDate, toDate, userScopeId, teamLeadScopeId)
                .stream()
                .map(meetingMapper::toCalendarEvent)
                .forEach(events::add);

        if (includeTasks) {
            List<Task> tasks = taskRepository.searchTasks(
                    null, null, null, null, null, null, false,
                    Instant.now(), userScopeId, teamLeadScopeId, PageRequest.of(0, 200)
            ).getContent();

            tasks.stream()
                    .filter(t -> t.getDueDate() != null
                            && !t.getDueDate().isBefore(fromDate)
                            && !t.getDueDate().isAfter(toDate))
                    .map(t -> CalendarEventResponse.builder()
                            .eventKey("TASK-" + t.getId())
                            .sourceId(t.getId())
                            .eventType("TASK")
                            .title(t.getTitle())
                            .subtitle(t.getPriority() != null ? t.getPriority().name() + " PRIORITY" : null)
                            .status(t.getStatus() != null ? t.getStatus().name() : null)
                            .startTime(t.getDueDate())
                            .endTime(t.getDueDate().plusSeconds(1800))
                            .ownerId(t.getAssignee() != null ? t.getAssignee().getId() : null)
                            .ownerName(t.getAssignee() != null ? t.getAssignee().getFullName() : null)
                            .contactId(t.getContact() != null ? t.getContact().getId() : null)
                            .contactName(t.getContact() != null ? t.getContact().getFullName() : null)
                            .build())
                    .forEach(events::add);
        }

        if (includeFollowUps) {
            List<FollowUp> followUps = followUpRepository.searchFollowUps(
                    null, null, null, null, null, userScopeId, teamLeadScopeId, PageRequest.of(0, 200)
            ).getContent();

            followUps.stream()
                    .filter(f -> f.getScheduledAt() != null
                            && !f.getScheduledAt().isBefore(fromDate)
                            && !f.getScheduledAt().isAfter(toDate))
                    .map(f -> CalendarEventResponse.builder()
                            .eventKey("FOLLOW_UP-" + f.getId())
                            .sourceId(f.getId())
                            .eventType("FOLLOW_UP")
                            .title(f.getType().name() + " Follow-Up")
                            .subtitle(f.getNotes())
                            .status(f.getCompletedAt() != null ? "COMPLETED" : "SCHEDULED")
                            .startTime(f.getScheduledAt())
                            .endTime(f.getScheduledAt().plusSeconds(1800))
                            .ownerId(f.getAssignedTo() != null ? f.getAssignedTo().getId() : null)
                            .ownerName(f.getAssignedTo() != null ? f.getAssignedTo().getFullName() : null)
                            .contactId(f.getContact() != null ? f.getContact().getId() : null)
                            .contactName(f.getContact() != null ? f.getContact().getFullName() : null)
                            .build())
                    .forEach(events::add);
        }

        events.sort(Comparator.comparing(CalendarEventResponse::getStartTime));
        return events;
    }
}