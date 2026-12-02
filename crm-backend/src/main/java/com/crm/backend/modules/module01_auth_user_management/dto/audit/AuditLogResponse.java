package com.crm.backend.modules.module01_auth_user_management.dto.audit;

import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
public class AuditLogResponse {

    private final Long id;
    private final Long actorUserId;
    private final String actorFullName;
    private final String actorEmail;
    private final String action;
    private final String entityType;
    private final Long entityId;
    private final String details;
    private final String ipAddress;
    private final Instant createdAt;
}