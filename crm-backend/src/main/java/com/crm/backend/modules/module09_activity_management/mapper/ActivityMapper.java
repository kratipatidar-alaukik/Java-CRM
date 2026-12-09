package com.crm.backend.modules.module09_activity_management.mapper;

import com.crm.backend.modules.module09_activity_management.dto.ActivityCommentResponse;
import com.crm.backend.modules.module09_activity_management.dto.ActivityResponse;
import com.crm.backend.modules.module09_activity_management.dto.TimelineItemResponse;
import com.crm.backend.modules.module09_activity_management.entity.Activity;
import com.crm.backend.modules.module09_activity_management.entity.ActivityComment;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ActivityMapper {

    public ActivityResponse toResponse(Activity activity) {
        List<ActivityCommentResponse> commentResponses = activity.getComments() == null
                ? List.of()
                : activity.getComments().stream()
                .map(this::toCommentResponse)
                .toList();

        return ActivityResponse.builder()
                .id(activity.getId())
                .activityType(activity.getActivityType())
                .direction(activity.getDirection())
                .subject(activity.getSubject())
                .description(activity.getDescription())
                .outcome(activity.getOutcome())
                .durationMinutes(activity.getDurationMinutes())
                .occurredAt(activity.getOccurredAt())
                .isPinned(activity.getIsPinned())
                .contactId(activity.getContact() != null ? activity.getContact().getId() : null)
                .contactName(activity.getContact() != null ? activity.getContact().getFullName() : null)
                .companyId(activity.getCompanyId())
                .leadId(activity.getLeadId())
                .dealId(activity.getDealId())
                .taskId(activity.getTask() != null ? activity.getTask().getId() : null)
                .taskTitle(activity.getTask() != null ? activity.getTask().getTitle() : null)
                .meetingId(activity.getMeeting() != null ? activity.getMeeting().getId() : null)
                .meetingTitle(activity.getMeeting() != null ? activity.getMeeting().getTitle() : null)
                .performedById(activity.getPerformedBy() != null ? activity.getPerformedBy().getId() : null)
                .performedByName(activity.getPerformedBy() != null ? activity.getPerformedBy().getFullName() : null)
                .comments(commentResponses)
                .createdAt(activity.getCreatedAt())
                .updatedAt(activity.getUpdatedAt())
                .build();
    }

    public ActivityCommentResponse toCommentResponse(ActivityComment comment) {
        return ActivityCommentResponse.builder()
                .id(comment.getId())
                .activityId(comment.getActivity() != null ? comment.getActivity().getId() : null)
                .authorId(comment.getAuthor() != null ? comment.getAuthor().getId() : null)
                .authorName(comment.getAuthor() != null ? comment.getAuthor().getFullName() : null)
                .body(comment.getBody())
                .createdAt(comment.getCreatedAt())
                .updatedAt(comment.getUpdatedAt())
                .build();
    }

    public TimelineItemResponse toTimelineItem(Activity activity) {
        return TimelineItemResponse.builder()
                .itemKey("ACTIVITY-" + activity.getId())
                .sourceType("ACTIVITY")
                .sourceId(activity.getId())
                .category(activity.getActivityType() != null ? activity.getActivityType().name() : "NOTE")
                .title(activity.getSubject())
                .description(activity.getDescription())
                .statusOrOutcome(activity.getOutcome())
                .occurredAt(activity.getOccurredAt())
                .actorId(activity.getPerformedBy() != null ? activity.getPerformedBy().getId() : null)
                .actorName(activity.getPerformedBy() != null ? activity.getPerformedBy().getFullName() : null)
                .contactId(activity.getContact() != null ? activity.getContact().getId() : null)
                .contactName(activity.getContact() != null ? activity.getContact().getFullName() : null)
                .leadId(activity.getLeadId())
                .dealId(activity.getDealId())
                .pinned(Boolean.TRUE.equals(activity.getIsPinned()))
                .build();
    }
}