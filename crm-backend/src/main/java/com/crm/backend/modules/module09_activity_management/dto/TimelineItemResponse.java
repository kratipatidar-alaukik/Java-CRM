package com.crm.backend.modules.module09_activity_management.dto;

import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
public class TimelineItemResponse {

    private final String itemKey;
    private final String sourceType;
    private final Long sourceId;
    private final String category;
    private final String title;
    private final String description;
    private final String statusOrOutcome;
    private final Instant occurredAt;
    private final Long actorId;
    private final String actorName;
    private final Long contactId;
    private final String contactName;
    private final Long leadId;
    private final Long dealId;
    private final boolean pinned;
}