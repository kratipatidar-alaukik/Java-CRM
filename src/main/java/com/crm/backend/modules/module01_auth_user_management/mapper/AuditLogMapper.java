package com.crm.backend.modules.module01_auth_user_management.mapper;

import com.crm.backend.modules.module01_auth_user_management.dto.audit.AuditLogResponse;
import com.crm.backend.modules.module01_auth_user_management.entity.AuditLog;
import org.springframework.stereotype.Component;

@Component
public class AuditLogMapper {

    public AuditLogResponse toResponse(AuditLog auditLog) {
        if (auditLog == null) {
            return null;
        }

        return AuditLogResponse.builder()
                .id(auditLog.getId())
                .actorUserId(auditLog.getActor() != null ? auditLog.getActor().getId() : null)
                .actorFullName(auditLog.getActor() != null ? auditLog.getActor().getFullName() : "SYSTEM")
                .actorEmail(auditLog.getActor() != null ? auditLog.getActor().getEmail() : null)
                .action(auditLog.getAction())
                .entityType(auditLog.getEntityType())
                .entityId(auditLog.getEntityId())
                .details(auditLog.getDetails())
                .ipAddress(auditLog.getIpAddress())
                .createdAt(auditLog.getCreatedAt())
                .build();
    }
}