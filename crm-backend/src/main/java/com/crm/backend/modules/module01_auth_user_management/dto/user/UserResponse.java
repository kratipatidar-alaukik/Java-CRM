package com.crm.backend.modules.module01_auth_user_management.dto.user;

import com.crm.backend.modules.module01_auth_user_management.entity.RoleName;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
public class UserResponse {

    private final Long id;
    private final String firstName;
    private final String lastName;
    private final String fullName;
    private final String email;
    private final String phone;
    private final Long roleId;
    private final RoleName role;
    private final int hierarchyLevel;
    private final Long managerId;
    private final String managerName;
    private final Long teamId;
    private final String teamName;
    private final Boolean isActive;
    private final Instant lastLoginAt;
    private final Instant createdAt;
    private final Instant updatedAt;
}