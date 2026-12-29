package com.crm.backend.modules.module01_auth_user_management.dto.user;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UpdateUserStatusRequest {

    @NotNull(message = "Active status is required")
    private Boolean isActive;
}