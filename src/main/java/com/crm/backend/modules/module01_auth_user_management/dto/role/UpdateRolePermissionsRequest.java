package com.crm.backend.modules.module01_auth_user_management.dto.role;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.util.Set;

@Getter
@Setter
public class UpdateRolePermissionsRequest {

    @NotNull(message = "Permission IDs set is required")
    private Set<Long> permissionIds;
}