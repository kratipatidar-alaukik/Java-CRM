package com.crm.backend.modules.module07_task_followup.dto.followup;

import com.crm.backend.modules.module07_task_followup.entity.FollowUpType;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
public class FollowUpResponse {

    private final Long id;
    private final FollowUpType type;
    private final String notes;
    private final Instant scheduledAt;
    private final Instant completedAt;
    private final Long leadId;
    private final Long contactId;
    private final String contactName;
    private final Long dealId;
    private final Long assignedToId;
    private final String assignedToName;
    private final Long createdById;
    private final String createdByName;
    private final Instant createdAt;
    private final Instant updatedAt;
}