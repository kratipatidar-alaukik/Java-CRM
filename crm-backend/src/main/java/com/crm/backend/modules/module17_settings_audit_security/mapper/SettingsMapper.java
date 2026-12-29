package com.crm.backend.modules.module17_settings_audit_security.mapper;

import com.crm.backend.modules.module17_settings_audit_security.dto.CompanySettingsResponse;
import com.crm.backend.modules.module17_settings_audit_security.dto.SecurityPolicyResponse;
import com.crm.backend.modules.module17_settings_audit_security.dto.SystemBackupResponse;
import com.crm.backend.modules.module17_settings_audit_security.entity.CompanySettings;
import com.crm.backend.modules.module17_settings_audit_security.entity.SecurityPolicy;
import com.crm.backend.modules.module17_settings_audit_security.entity.SystemBackupLog;
import org.springframework.stereotype.Component;

@Component
public class SettingsMapper {

    public CompanySettingsResponse toCompanyResponse(CompanySettings entity) {
        return CompanySettingsResponse.builder()
                .id(entity.getId())
                .companyName(entity.getCompanyName())
                .legalName(entity.getLegalName())
                .defaultCurrency(entity.getDefaultCurrency())
                .defaultTimezone(entity.getDefaultTimezone())
                .dateFormat(entity.getDateFormat())
                .fiscalYearStartMonth(entity.getFiscalYearStartMonth())
                .supportEmail(entity.getSupportEmail())
                .adminNotificationEmail(entity.getAdminNotificationEmail())
                .websiteUrl(entity.getWebsiteUrl())
                .updatedById(entity.getUpdatedBy() != null ? entity.getUpdatedBy().getId() : null)
                .updatedByName(entity.getUpdatedBy() != null ? entity.getUpdatedBy().getFullName() : null)
                .updatedAt(entity.getUpdatedAt())
                .build();
    }

    public SecurityPolicyResponse toSecurityPolicyResponse(SecurityPolicy entity) {
        return SecurityPolicyResponse.builder()
                .id(entity.getId())
                .minPasswordLength(entity.getMinPasswordLength())
                .passwordExpiryDays(entity.getPasswordExpiryDays())
                .requireUppercase(entity.getRequireUppercase())
                .requireLowercase(entity.getRequireLowercase())
                .requireNumber(entity.getRequireNumber())
                .requireSpecialChar(entity.getRequireSpecialChar())
                .maxFailedLoginAttempts(entity.getMaxFailedLoginAttempts())
                .lockoutDurationMinutes(entity.getLockoutDurationMinutes())
                .sessionTimeoutMinutes(entity.getSessionTimeoutMinutes())
                .enforceTwoFactor(entity.getEnforceTwoFactor())
                .ipAllowlistEnabled(entity.getIpAllowlistEnabled())
                .allowedIpRanges(entity.getAllowedIpRanges())
                .updatedById(entity.getUpdatedBy() != null ? entity.getUpdatedBy().getId() : null)
                .updatedByName(entity.getUpdatedBy() != null ? entity.getUpdatedBy().getFullName() : null)
                .updatedAt(entity.getUpdatedAt())
                .build();
    }

    public SystemBackupResponse toBackupResponse(SystemBackupLog entity) {
        return SystemBackupResponse.builder()
                .id(entity.getId())
                .snapshotName(entity.getSnapshotName())
                .triggerType(entity.getTriggerType())
                .status(entity.getStatus())
                .storageLocation(entity.getStorageLocation())
                .sizeBytes(entity.getSizeBytes())
                .notes(entity.getNotes())
                .completedAt(entity.getCompletedAt())
                .triggeredById(entity.getTriggeredBy() != null ? entity.getTriggeredBy().getId() : null)
                .triggeredByName(entity.getTriggeredBy() != null ? entity.getTriggeredBy().getFullName() : null)
                .createdAt(entity.getCreatedAt())
                .build();
    }
}