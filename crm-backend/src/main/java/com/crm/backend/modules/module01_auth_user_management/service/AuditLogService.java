package com.crm.backend.modules.module01_auth_user_management.service;

import com.crm.backend.common.dto.PagedResponse;
import com.crm.backend.modules.module01_auth_user_management.dto.audit.AuditLogResponse;
import com.crm.backend.modules.module01_auth_user_management.entity.AuditLog;
import com.crm.backend.modules.module01_auth_user_management.entity.User;
import com.crm.backend.modules.module01_auth_user_management.mapper.AuditLogMapper;
import com.crm.backend.modules.module01_auth_user_management.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;
    private final AuditLogMapper auditLogMapper;

    @Transactional
    public void log(User actor, String action, String entityType, Long entityId, String details, String ipAddress) {
        auditLogRepository.save(AuditLog.create(actor, action, entityType, entityId, details, ipAddress));
    }

    @Transactional
    public void logSystem(String action, String entityType, Long entityId, String details) {
        auditLogRepository.save(AuditLog.systemAction(action, entityType, entityId, details));
    }

    @Transactional(readOnly = true)
    public PagedResponse<AuditLogResponse> searchAuditLogs(
            Long actorUserId,
            String entityType,
            Long entityId,
            String action,
            boolean excludeSuperAdmin,
            Pageable pageable
    ) {
        String normalizedEntityType = (entityType == null || entityType.isBlank()) ? null : entityType.trim();
        String normalizedAction = (action == null || action.isBlank()) ? null : action.trim();

        Page<AuditLogResponse> page = auditLogRepository
                .searchAuditLogs(actorUserId, normalizedEntityType, entityId, normalizedAction, excludeSuperAdmin, pageable)
                .map(auditLogMapper::toResponse);

        return PagedResponse.from(page);
    }
}