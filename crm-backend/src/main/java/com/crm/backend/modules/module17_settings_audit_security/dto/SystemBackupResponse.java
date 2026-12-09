package com.crm.backend.modules.module17_settings_audit_security.dto;

import com.crm.backend.modules.module17_settings_audit_security.entity.BackupStatus;
import com.crm.backend.modules.module17_settings_audit_security.entity.BackupTriggerType;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
public class SystemBackupResponse {

    private final Long id;
    private final String snapshotName;
    private final BackupTriggerType triggerType;
    private final BackupStatus status;
    private final String storageLocation;
    private final Long sizeBytes;
    private final String notes;
    private final Instant completedAt;
    private final Long triggeredById;
    private final String triggeredByName;
    private final Instant createdAt;
}