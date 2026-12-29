package com.crm.backend.modules.module03_lead_management.dto;

import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
public class LeadAssignmentHistoryResponse {

    private final Long id;
    private final Long leadId;
    private final Long fromUserId;
    private final String fromUserName;
    private final Long toUserId;
    private final String toUserName;
    private final Long assignedById;
    private final String assignedByName;
    private final String reason;
    private final Instant assignedAt;
}