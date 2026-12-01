package com.crm.backend.modules.module01_auth_user_management.mapper;

import com.crm.backend.modules.module01_auth_user_management.dto.login_history.LoginHistoryResponse;
import com.crm.backend.modules.module01_auth_user_management.entity.LoginHistory;
import org.springframework.stereotype.Component;

@Component
public class LoginHistoryMapper {

    public LoginHistoryResponse toResponse(LoginHistory record) {
        if (record == null) {
            return null;
        }

        return LoginHistoryResponse.builder()
                .id(record.getId())
                .userId(record.getUser() != null ? record.getUser().getId() : null)
                .userFullName(record.getUser() != null ? record.getUser().getFullName() : null)
                .emailAttempted(record.getEmailAttempted())
                .status(record.getStatus())
                .ipAddress(record.getIpAddress())
                .userAgent(record.getUserAgent())
                .failureReason(record.getFailureReason())
                .loggedInAt(record.getLoggedInAt())
                .build();
    }
}