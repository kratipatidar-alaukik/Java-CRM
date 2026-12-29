package com.crm.backend.modules.module09_activity_management.dto;

import com.crm.backend.modules.module09_activity_management.entity.ActivityDirection;
import com.crm.backend.modules.module09_activity_management.entity.ActivityType;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.List;

@Getter
@Builder
public class ActivityResponse {

    private final Long id;
    private final ActivityType activityType;
    private final ActivityDirection direction;
    private final String subject;
    private final String description;
    private final String outcome;
    private final Integer durationMinutes;
    private final Instant occurredAt;
    private final Boolean isPinned;
    private final Long contactId;
    private final String contactName;
    private final Long companyId;
    private final Long leadId;
    private final Long dealId;
    private final Long taskId;
    private final String taskTitle;
    private final Long meetingId;
    private final String meetingTitle;
    private final Long performedById;
    private final String performedByName;
    private final List<ActivityCommentResponse> comments;
    private final Instant createdAt;
    private final Instant updatedAt;
}