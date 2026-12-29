package com.crm.backend.modules.module02_dashboard.dto;

import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
public class RecentActivityResponse {

    private final Long id;
    private final String actorName;
    private final String action;
    private final String entityType;
    private final Long entityId;
    private final Instant createdAt;
}