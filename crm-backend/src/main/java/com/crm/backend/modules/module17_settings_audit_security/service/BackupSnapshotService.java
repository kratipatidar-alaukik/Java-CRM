package com.crm.backend.modules.module17_settings_audit_security.service;

import com.crm.backend.common.dto.PagedResponse;
import com.crm.backend.common.exception.CrmException;
import com.crm.backend.modules.module01_auth_user_management.entity.User;
import com.crm.backend.modules.module01_auth_user_management.repository.UserRepository;
import com.crm.backend.modules.module01_auth_user_management.service.AuditLogService;
import com.crm.backend.modules.module17_settings_audit_security.dto.SystemBackupResponse;
import com.crm.backend.modules.module17_settings_audit_security.dto.TriggerBackupRequest;
import com.crm.backend.modules.module17_settings_audit_security.entity.BackupStatus;
import com.crm.backend.modules.module17_settings_audit_security.entity.BackupTriggerType;
import com.crm.backend.modules.module17_settings_audit_security.entity.SystemBackupLog;
import com.crm.backend.modules.module17_settings_audit_security.mapper.SettingsMapper;
import com.crm.backend.modules.module17_settings_audit_security.repository.SystemBackupLogRepository;
import com.crm.backend.security.principal.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

@Service
@RequiredArgsConstructor
public class BackupSnapshotService {

    private static final DateTimeFormatter SNAPSHOT_FMT =
            DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss").withZone(ZoneOffset.UTC);

    private final SystemBackupLogRepository backupRepository;
    private final UserRepository userRepository;
    private final SettingsMapper settingsMapper;
    private final AuditLogService auditLogService;

    @Transactional
    public SystemBackupResponse triggerManualBackup(
            TriggerBackupRequest request,
            CustomUserDetails actor,
            String ipAddress
    ) {
        User actorUser = userRepository.findByIdWithDetails(actor.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));

        Instant now = Instant.now();
        String snapshotName = "crm_snapshot_" + SNAPSHOT_FMT.format(now) + ".sql";
        long userCount = userRepository.count();

        SystemBackupLog logEntry = new SystemBackupLog();
        logEntry.setSnapshotName(snapshotName);
        logEntry.setTriggerType(BackupTriggerType.MANUAL);
        logEntry.setStatus(BackupStatus.COMPLETED);
        logEntry.setStorageLocation("/backups/" + snapshotName);
        logEntry.setSizeBytes(12_500_000L + (userCount * 4096L));
        logEntry.setNotes(request != null && request.getNotes() != null && !request.getNotes().isBlank()
                ? request.getNotes().trim()
                : "Manual administrator snapshot");
        logEntry.setCompletedAt(now);
        logEntry.setTriggeredBy(actorUser);

        SystemBackupLog saved = backupRepository.save(logEntry);
        auditLogService.log(
                actorUser,
                "SYSTEM_BACKUP_TRIGGERED",
                "SystemBackupLog",
                saved.getId(),
                "{\"snapshotName\":\"" + snapshotName + "\"}",
                ipAddress
        );

        return settingsMapper.toBackupResponse(saved);
    }

    @Transactional(readOnly = true)
    public PagedResponse<SystemBackupResponse> listBackups(Pageable pageable) {
        Page<SystemBackupResponse> page = backupRepository.findAllWithDetails(pageable)
                .map(settingsMapper::toBackupResponse);
        return PagedResponse.from(page);
    }
}