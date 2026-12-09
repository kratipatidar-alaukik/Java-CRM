package com.crm.backend.modules.module09_activity_management.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class ActivitySummaryResponse {

    private final long totalActivities;
    private final long callCount;
    private final long emailCount;
    private final long meetingCount;
    private final long noteCount;
    private final long pinnedCount;
}