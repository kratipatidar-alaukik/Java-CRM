package com.crm.backend.modules.module09_activity_management.service;

import com.crm.backend.modules.module01_auth_user_management.entity.RoleName;
import com.crm.backend.modules.module07_task_followup.repository.FollowUpRepository;
import com.crm.backend.modules.module07_task_followup.repository.TaskRepository;
import com.crm.backend.modules.module08_meeting_calendar.repository.MeetingRepository;
import com.crm.backend.modules.module09_activity_management.dto.TimelineItemResponse;
import com.crm.backend.modules.module09_activity_management.mapper.ActivityMapper;
import com.crm.backend.modules.module09_activity_management.repository.ActivityRepository;
import com.crm.backend.security.principal.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TimelineService {

    private final ActivityRepository activityRepository;
    private final TaskRepository taskRepository;
    private final FollowUpRepository followUpRepository;
    private final MeetingRepository meetingRepository;
    private final ActivityMapper activityMapper;

    @Transactional(readOnly = true)
    public List<TimelineItemResponse> getUnifiedTimeline(
            Long contactId,
            Long companyId,
            Long leadId,
            Long dealId,
            int limit,
            CustomUserDetails actor
    ) {
        Long userScopeId = actor.getRoleName() == RoleName.EMPLOYEE ? actor.getId() : null;
        Long teamLeadScopeId = actor.getRoleName() == RoleName.TEAM_LEAD ? actor.getId() : null;
        boolean excludeSuperAdmin = actor.getRoleName() != RoleName.SUPER_ADMIN;

        int fetchSize = Math.min(Math.max(limit, 10), 100);
        List<TimelineItemResponse> items = new ArrayList<>();

        activityRepository.searchActivities(
                        null, null, contactId, companyId, leadId, dealId, (Boolean) null,
                        null, null, userScopeId, teamLeadScopeId, excludeSuperAdmin,
                        PageRequest.of(0, fetchSize, Sort.by("occurredAt").descending())
                ).getContent().stream()
                .map(activityMapper::toTimelineItem)
                .forEach(items::add);

        boolean companyOnlyFilter = companyId != null && contactId == null && leadId == null && dealId == null;
        if (!companyOnlyFilter) {
            taskRepository.searchTasks(
                            null, null, null, contactId, leadId, dealId, null, userScopeId, teamLeadScopeId, excludeSuperAdmin,
                            PageRequest.of(0, fetchSize, Sort.by("dueDate").descending())
                    ).getContent().stream()
                    .map(t -> TimelineItemResponse.builder()
                            .itemKey("TASK-" + t.getId())
                            .sourceType("TASK")
                            .sourceId(t.getId())
                            .category(t.getPriority() != null ? t.getPriority().name() : "TASK")
                            .title(t.getTitle())
                            .description(t.getDescription())
                            .statusOrOutcome(t.getStatus() != null ? t.getStatus().name() : null)
                            .occurredAt(t.getDueDate())
                            .actorId(t.getAssignee() != null ? t.getAssignee().getId() : null)
                            .actorName(t.getAssignee() != null ? t.getAssignee().getFullName() : null)
                            .contactId(t.getContact() != null ? t.getContact().getId() : null)
                            .contactName(t.getContact() != null ? t.getContact().getFullName() : null)
                            .leadId(t.getLeadId())
                            .dealId(t.getDealId())
                            .pinned(false)
                            .build())
                    .forEach(items::add);

            followUpRepository.searchFollowUps(
                            null, contactId, leadId, dealId, null, userScopeId, teamLeadScopeId, excludeSuperAdmin,
                            PageRequest.of(0, fetchSize, Sort.by("scheduledAt").descending())
                    ).getContent().stream()
                    .map(f -> TimelineItemResponse.builder()
                            .itemKey("FOLLOW_UP-" + f.getId())
                            .sourceType("FOLLOW_UP")
                            .sourceId(f.getId())
                            .category(f.getType() != null ? f.getType().name() : "FOLLOW_UP")
                            .title((f.getType() != null ? f.getType().name() : "CRM") + " Follow-Up")
                            .description(f.getNotes())
                            .statusOrOutcome(f.getCompletedAt() != null ? "COMPLETED" : "SCHEDULED")
                            .occurredAt(f.getScheduledAt())
                            .actorId(f.getAssignedTo() != null ? f.getAssignedTo().getId() : null)
                            .actorName(f.getAssignedTo() != null ? f.getAssignedTo().getFullName() : null)
                            .contactId(f.getContact() != null ? f.getContact().getId() : null)
                            .contactName(f.getContact() != null ? f.getContact().getFullName() : null)
                            .leadId(f.getLeadId())
                            .dealId(f.getDealId())
                            .pinned(false)
                            .build())
                    .forEach(items::add);

            meetingRepository.searchMeetings(
                            null, null, null, contactId, leadId, dealId, null, null,
                            userScopeId, teamLeadScopeId, excludeSuperAdmin, actor.getId(),
                            PageRequest.of(0, fetchSize, Sort.by("startTime").descending())
                    ).getContent().stream()
                    .map(m -> TimelineItemResponse.builder()
                            .itemKey("MEETING-" + m.getId())
                            .sourceType("MEETING")
                            .sourceId(m.getId())
                            .category(m.getMeetingType() != null ? m.getMeetingType().name() : "MEETING")
                            .title(m.getTitle())
                            .description(m.getOutcomeNotes() != null ? m.getOutcomeNotes() : m.getAgenda())
                            .statusOrOutcome(m.getStatus() != null ? m.getStatus().name() : null)
                            .occurredAt(m.getStartTime())
                            .actorId(m.getOrganizer() != null ? m.getOrganizer().getId() : null)
                            .actorName(m.getOrganizer() != null ? m.getOrganizer().getFullName() : null)
                            .contactId(m.getContact() != null ? m.getContact().getId() : null)
                            .contactName(m.getContact() != null ? m.getContact().getFullName() : null)
                            .leadId(m.getLeadId())
                            .dealId(m.getDealId())
                            .pinned(false)
                            .build())
                    .forEach(items::add);
        }

        items.sort(
                Comparator.comparing(TimelineItemResponse::isPinned).reversed()
                        .thenComparing(TimelineItemResponse::getOccurredAt, Comparator.nullsLast(Comparator.reverseOrder()))
        );

        return items.size() > fetchSize ? items.subList(0, fetchSize) : items;
    }
}