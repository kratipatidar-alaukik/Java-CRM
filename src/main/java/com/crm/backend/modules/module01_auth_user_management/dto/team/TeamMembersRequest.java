package com.crm.backend.modules.module01_auth_user_management.dto.team;

import jakarta.validation.constraints.NotEmpty;
import lombok.Getter;
import lombok.Setter;

import java.util.Set;

@Getter
@Setter
public class TeamMembersRequest {

    @NotEmpty(message = "At least one user ID is required")
    private Set<Long> userIds;
}