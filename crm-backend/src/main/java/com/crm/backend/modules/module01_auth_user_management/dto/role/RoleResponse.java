package com.crm.backend.modules.module01_auth_user_management.dto.role;

import com.crm.backend.modules.module01_auth_user_management.dto.permission.PermissionResponse;
import com.crm.backend.modules.module01_auth_user_management.entity.RoleName;
import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
public class RoleResponse {

    private final Long id;
    private final RoleName name;
    private final Integer hierarchyLevel;
    private final String description;
    private final List<PermissionResponse> permissions;
}