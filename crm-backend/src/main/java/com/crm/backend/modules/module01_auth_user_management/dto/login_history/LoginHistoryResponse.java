package com.crm.backend.modules.module01_auth_user_management.dto.login_history;

import com.crm.backend.modules.module01_auth_user_management.entity.LoginStatus;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
public class LoginHistoryResponse {

    private final Long id;
    private final Long userId;
    private final String userFullName;
    private final String emailAttempted;
    private final LoginStatus status;
    private final String ipAddress;
    private final String userAgent;
    private final String failureReason;
    private final Instant loggedInAt;
}