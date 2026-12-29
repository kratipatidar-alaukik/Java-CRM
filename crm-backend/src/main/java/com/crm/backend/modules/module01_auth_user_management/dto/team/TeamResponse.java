package com.crm.backend.modules.module01_auth_user_management.dto.team;

import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
public class TeamResponse {

    private final Long id;
    private final String name;
    private final String description;
    private final Long adminId;
    private final String adminName;
    private final Long teamLeadId;
    private final String teamLeadName;
    private final Boolean isActive;
    private final long activeMemberCount;
    private final Instant createdAt;
    private final Instant updatedAt;
}