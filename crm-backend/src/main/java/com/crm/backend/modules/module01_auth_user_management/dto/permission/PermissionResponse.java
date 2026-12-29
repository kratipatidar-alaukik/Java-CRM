package com.crm.backend.modules.module01_auth_user_management.dto.permission;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class PermissionResponse {

    private final Long id;
    private final String code;
    private final String moduleName;
    private final String description;
}