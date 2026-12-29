package com.crm.backend.modules.module09_activity_management.service;

import com.crm.backend.common.dto.PagedResponse;
import com.crm.backend.common.exception.CrmException;
import com.crm.backend.modules.module01_auth_user_management.entity.RoleName;
import com.crm.backend.modules.module01_auth_user_management.entity.User;
import com.crm.backend.modules.module01_auth_user_management.repository.UserRepository;
import com.crm.backend.modules.module01_auth_user_management.service.AuditLogService;
import com.crm.backend.modules.module04_contact_management.entity.Contact;
import com.crm.backend.modules.module04_contact_management.repository.ContactRepository;
import com.crm.backend.modules.module07_task_followup.entity.Task;
import com.crm.backend.modules.module07_task_followup.repository.TaskRepository;
import com.crm.backend.modules.module08_meeting_calendar.entity.Meeting;
import com.crm.backend.modules.module08_meeting_calendar.repository.MeetingRepository;
import com.crm.backend.modules.module09_activity_management.dto.ActivityCommentRequest;
import com.crm.backend.modules.module09_activity_management.dto.ActivityResponse;
import com.crm.backend.modules.module09_activity_management.dto.ActivitySummaryResponse;
import com.crm.backend.modules.module09_activity_management.dto.CreateActivityRequest;
import com.crm.backend.modules.module09_activity_management.dto.UpdateActivityRequest;
import com.crm.backend.modules.module09_activity_management.entity.Activity;
import com.crm.backend.modules.module09_activity_management.entity.ActivityComment;
import com.crm.backend.modules.module09_activity_management.entity.ActivityType;
import com.crm.backend.modules.module09_activity_management.mapper.ActivityMapper;
import com.crm.backend.modules.module09_activity_management.repository.ActivityCommentRepository;
import com.crm.backend.modules.module09_activity_management.repository.ActivityRepository;
import com.crm.backend.modules.module09_activity_management.validation.ActivityValidator;
import com.crm.backend.security.principal.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class ActivityService {

    private final ActivityRepository activityRepository;
    private final ActivityCommentRepository commentRepository;
    private final UserRepository userRepository;
    private final ContactRepository contactRepository;
    private final TaskRepository taskRepository;
    private final MeetingRepository meetingRepository;
    private final ActivityMapper activityMapper;
    private final ActivityValidator activityValidator;
    private final AuditLogService auditLogService;

    @Transactional
    public ActivityResponse createActivity(CreateActivityRequest request, CustomUserDetails actor, String ipAddress) {
        activityValidator.validate(request.getActivityType(), request.getDurationMinutes());

        User actorUser = userRepository.findByIdWithDetails(actor.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));

        Activity activity = new Activity();
        activity.setActivityType(request.getActivityType());
        activity.setDirection(request.getDirection());
        activity.setSubject(request.getSubject().trim());
        activity.setDescription(trimOrNull(request.getDescription()));
        activity.setOutcome(trimOrNull(request.getOutcome()));
        activity.setDurationMinutes(request.getDurationMinutes());
        activity.setOccurredAt(request.getOccurredAt() != null ? request.getOccurredAt() : Instant.now());
        activity.setIsPinned(Boolean.TRUE.equals(request.getIsPinned()));
        activity.setContact(resolveContact(request.getContactId()));
        activity.setCompanyId(request.getCompanyId());
        activity.setLeadId(request.getLeadId());
        activity.setDealId(request.getDealId());
        activity.setTask(resolveTask(request.getTaskId()));
        activity.setMeeting(resolveMeeting(request.getMeetingId()));
        activity.setPerformedBy(actorUser);

        Activity saved = activityRepository.save(activity);
        auditLogService.log(
                actorUser,
                "ACTIVITY_CREATED",
                "Activity",
                saved.getId(),
                "{\"type\":\"" + saved.getActivityType() + "\"}",
                ipAddress
        );

        return activityMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public PagedResponse<ActivityResponse> listActivities(
            String search,
            ActivityType activityType,
            Long contactId,
            Long companyId,
            Long leadId,
            Long dealId,
            boolean pinnedOnly,
            Instant fromDate,
            Instant toDate,
            Pageable pageable,
            CustomUserDetails actor
    ) {
        Long userScopeId = actor.getRoleName() == RoleName.EMPLOYEE ? actor.getId() : null;
        Long teamLeadScopeId = actor.getRoleName() == RoleName.TEAM_LEAD ? actor.getId() : null;
        boolean excludeSuperAdmin = actor.getRoleName() != RoleName.SUPER_ADMIN;

        Page<ActivityResponse> page = activityRepository.searchActivities(
                trimOrNull(search),
                activityType,
                contactId,
                companyId,
                leadId,
                dealId,
                pinnedOnly ? Boolean.TRUE : null,
                fromDate,
                toDate,
                userScopeId,
                teamLeadScopeId,
                excludeSuperAdmin,
                pageable
        ).map(activityMapper::toResponse);

        return PagedResponse.from(page);
    }

    @Transactional(readOnly = true)
    public ActivityResponse getActivityById(Long id, CustomUserDetails actor) {
        Activity activity = activityRepository.findByIdWithDetails(id)
                .orElseThrow(() -> CrmException.notFound("Activity not found with id: " + id));
        assertCanAccess(actor, activity);
        return activityMapper.toResponse(activity);
    }

    @Transactional
    public ActivityResponse updateActivity(
            Long id,
            UpdateActivityRequest request,
            CustomUserDetails actor,
            String ipAddress
    ) {
        Activity activity = activityRepository.findByIdWithDetails(id)
                .orElseThrow(() -> CrmException.notFound("Activity not found with id: " + id));

        assertCanAccess(actor, activity);
        activityValidator.validate(request.getActivityType(), request.getDurationMinutes());

        activity.setActivityType(request.getActivityType());
        activity.setDirection(request.getDirection());
        activity.setSubject(request.getSubject().trim());
        activity.setDescription(trimOrNull(request.getDescription()));
        activity.setOutcome(trimOrNull(request.getOutcome()));
        activity.setDurationMinutes(request.getDurationMinutes());
        activity.setOccurredAt(request.getOccurredAt());
        if (request.getIsPinned() != null) {
            activity.setIsPinned(request.getIsPinned());
        }
        activity.setContact(resolveContact(request.getContactId()));
        activity.setCompanyId(request.getCompanyId());
        activity.setLeadId(request.getLeadId());
        activity.setDealId(request.getDealId());
        activity.setTask(resolveTask(request.getTaskId()));
        activity.setMeeting(resolveMeeting(request.getMeetingId()));

        Activity saved = activityRepository.save(activity);
        User actorUser = userRepository.findById(actor.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));
        auditLogService.log(
                actorUser,
                "ACTIVITY_UPDATED",
                "Activity",
                saved.getId(),
                "{\"type\":\"" + saved.getActivityType() + "\"}",
                ipAddress
        );

        return activityMapper.toResponse(saved);
    }

    @Transactional
    public ActivityResponse togglePin(Long id, CustomUserDetails actor, String ipAddress) {
        Activity activity = activityRepository.findByIdWithDetails(id)
                .orElseThrow(() -> CrmException.notFound("Activity not found with id: " + id));

        assertCanAccess(actor, activity);
        boolean nextPinned = !Boolean.TRUE.equals(activity.getIsPinned());
        activity.setIsPinned(nextPinned);

        Activity saved = activityRepository.save(activity);
        User actorUser = userRepository.findById(actor.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));
        auditLogService.log(
                actorUser,
                "ACTIVITY_PIN_TOGGLED",
                "Activity",
                saved.getId(),
                "{\"isPinned\":" + nextPinned + "}",
                ipAddress
        );

        return activityMapper.toResponse(saved);
    }

    @Transactional
    public ActivityResponse addComment(
            Long activityId,
            ActivityCommentRequest request,
            CustomUserDetails actor,
            String ipAddress
    ) {
        Activity activity = activityRepository.findByIdWithDetails(activityId)
                .orElseThrow(() -> CrmException.notFound("Activity not found with id: " + activityId));

        assertCanAccess(actor, activity);

        User author = userRepository.findByIdWithDetails(actor.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));

        ActivityComment comment = new ActivityComment();
        comment.setAuthor(author);
        comment.setBody(request.getBody().trim());
        activity.addComment(comment);

        Activity saved = activityRepository.save(activity);
        auditLogService.log(
                author,
                "ACTIVITY_COMMENT_ADDED",
                "Activity",
                saved.getId(),
                "{}",
                ipAddress
        );

        return activityMapper.toResponse(saved);
    }

    @Transactional
    public ActivityResponse deleteComment(
            Long activityId,
            Long commentId,
            CustomUserDetails actor,
            String ipAddress
    ) {
        Activity activity = activityRepository.findByIdWithDetails(activityId)
                .orElseThrow(() -> CrmException.notFound("Activity not found with id: " + activityId));

        assertCanAccess(actor, activity);
        ActivityComment comment = commentRepository.findByIdAndActivityId(commentId, activityId)
                .orElseThrow(() -> CrmException.notFound("Activity comment not found"));

        if (actor.getRoleName() != RoleName.SUPER_ADMIN
                && comment.getAuthor() != null
                && comment.getAuthor().getRoleName() == RoleName.SUPER_ADMIN) {
            throw CrmException.forbidden("You do not have permission to delete a Super Admin comment");
        }
        boolean isAdmin = actor.getRoleName() == RoleName.SUPER_ADMIN || actor.getRoleName() == RoleName.ADMIN;
        boolean isAuthor = comment.getAuthor() != null && actor.getId().equals(comment.getAuthor().getId());
        if (!isAdmin && !isAuthor) {
            throw CrmException.forbidden("You do not have permission to delete this comment");
        }

        activity.getComments().remove(comment);
        commentRepository.delete(comment);

        User actorUser = userRepository.findById(actor.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));
        auditLogService.log(
                actorUser,
                "ACTIVITY_COMMENT_DELETED",
                "Activity",
                activityId,
                "{\"commentId\":" + commentId + "}",
                ipAddress
        );

        Activity refreshed = activityRepository.findByIdWithDetails(activityId)
                .orElseThrow(() -> CrmException.notFound("Activity not found with id: " + activityId));
        return activityMapper.toResponse(refreshed);
    }

    @Transactional
    public void deleteActivity(Long id, CustomUserDetails actor, String ipAddress) {
        Activity activity = activityRepository.findByIdWithDetails(id)
                .orElseThrow(() -> CrmException.notFound("Activity not found with id: " + id));

        assertCanAccess(actor, activity);

        User actorUser = userRepository.findById(actor.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));
        activityRepository.delete(activity);

        auditLogService.log(
                actorUser,
                "ACTIVITY_DELETED",
                "Activity",
                id,
                "{\"type\":\"" + activity.getActivityType() + "\"}",
                ipAddress
        );
    }

    @Transactional(readOnly = true)
    public ActivitySummaryResponse getSummary(CustomUserDetails actor) {
        Long userScopeId = actor.getRoleName() == RoleName.EMPLOYEE ? actor.getId() : null;
        Long teamLeadScopeId = actor.getRoleName() == RoleName.TEAM_LEAD ? actor.getId() : null;
        boolean excludeSuperAdmin = actor.getRoleName() != RoleName.SUPER_ADMIN;

        Object[] raw = activityRepository.getSummaryCounts(userScopeId, teamLeadScopeId, excludeSuperAdmin);
        Object[] counts = (raw != null && raw.length == 1 && raw[0] instanceof Object[])
                ? (Object[]) raw[0]
                : raw;

        return ActivitySummaryResponse.builder()
                .totalActivities(toLong(counts, 0))
                .callCount(toLong(counts, 1))
                .emailCount(toLong(counts, 2))
                .meetingCount(toLong(counts, 3))
                .noteCount(toLong(counts, 4))
                .pinnedCount(toLong(counts, 5))
                .build();
    }

    private Contact resolveContact(Long contactId) {
        if (contactId == null) return null;
        return contactRepository.findByIdWithDetails(contactId)
                .orElseThrow(() -> CrmException.notFound("Contact not found"));
    }

    private Task resolveTask(Long taskId) {
        if (taskId == null) return null;
        return taskRepository.findById(taskId)
                .orElseThrow(() -> CrmException.notFound("Task not found"));
    }

    private Meeting resolveMeeting(Long meetingId) {
        if (meetingId == null) return null;
        return meetingRepository.findById(meetingId)
                .orElseThrow(() -> CrmException.notFound("Meeting not found"));
    }

    private void assertCanAccess(CustomUserDetails actor, Activity activity) {
        if (actor.getRoleName() == RoleName.SUPER_ADMIN) {
            return;
        }
        User performer = activity.getPerformedBy();
        if (performer != null && performer.getRoleName() == RoleName.SUPER_ADMIN) {
            throw CrmException.forbidden("Super Admin activities are restricted to Super Admin");
        }
        if (actor.getRoleName() == RoleName.ADMIN) {
            return;
        }
        if (performer != null && actor.getId().equals(performer.getId())) {
            return;
        }
        if (actor.getRoleName() == RoleName.TEAM_LEAD && performer != null) {
            boolean direct = performer.getManager() != null && actor.getId().equals(performer.getManager().getId());
            boolean team = performer.getTeam() != null && performer.getTeam().getTeamLead() != null
                    && actor.getId().equals(performer.getTeam().getTeamLead().getId());
            if (direct || team) {
                return;
            }
        }
        throw CrmException.forbidden("You do not have permission to access this activity");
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
}