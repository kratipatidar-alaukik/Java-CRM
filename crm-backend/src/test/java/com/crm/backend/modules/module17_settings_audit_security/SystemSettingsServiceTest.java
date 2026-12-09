package com.crm.backend.modules.module17_settings_audit_security;

import com.crm.backend.common.exception.CrmException;
import com.crm.backend.modules.module01_auth_user_management.entity.Role;
import com.crm.backend.modules.module01_auth_user_management.entity.RoleName;
import com.crm.backend.modules.module01_auth_user_management.entity.User;
import com.crm.backend.modules.module01_auth_user_management.repository.UserRepository;
import com.crm.backend.modules.module01_auth_user_management.service.AuditLogService;
import com.crm.backend.modules.module17_settings_audit_security.dto.CompanySettingsRequest;
import com.crm.backend.modules.module17_settings_audit_security.dto.CompanySettingsResponse;
import com.crm.backend.modules.module17_settings_audit_security.dto.SecurityPolicyRequest;
import com.crm.backend.modules.module17_settings_audit_security.dto.SystemBackupResponse;
import com.crm.backend.modules.module17_settings_audit_security.dto.TriggerBackupRequest;
import com.crm.backend.modules.module17_settings_audit_security.entity.BackupStatus;
import com.crm.backend.modules.module17_settings_audit_security.entity.CompanySettings;
import com.crm.backend.modules.module17_settings_audit_security.entity.SystemBackupLog;
import com.crm.backend.modules.module17_settings_audit_security.mapper.SettingsMapper;
import com.crm.backend.modules.module17_settings_audit_security.repository.CompanySettingsRepository;
import com.crm.backend.modules.module17_settings_audit_security.repository.SecurityPolicyRepository;
import com.crm.backend.modules.module17_settings_audit_security.repository.SystemBackupLogRepository;
import com.crm.backend.modules.module17_settings_audit_security.service.BackupSnapshotService;
import com.crm.backend.modules.module17_settings_audit_security.service.SystemSettingsService;
import com.crm.backend.modules.module17_settings_audit_security.validation.SettingsValidator;
import com.crm.backend.security.principal.CustomUserDetails;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SystemSettingsServiceTest {

    @Mock
    private CompanySettingsRepository companySettingsRepository;
    @Mock
    private SecurityPolicyRepository securityPolicyRepository;
    @Mock
    private SystemBackupLogRepository backupLogRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private AuditLogService auditLogService;

    private SystemSettingsService settingsService;
    private BackupSnapshotService backupService;

    private User adminUser;
    private CustomUserDetails adminPrincipal;

    @BeforeEach
    void setUp() {
        SettingsMapper mapper = new SettingsMapper();
        settingsService = new SystemSettingsService(
                companySettingsRepository,
                securityPolicyRepository,
                userRepository,
                mapper,
                new SettingsValidator(),
                auditLogService
        );
        backupService = new BackupSnapshotService(
                backupLogRepository,
                userRepository,
                mapper,
                auditLogService
        );

        Role adminRole = new Role();
        adminRole.setName(RoleName.ADMIN);
        adminRole.setHierarchyLevel(3);

        adminUser = new User();
        adminUser.setId(2L);
        adminUser.setFirstName("System");
        adminUser.setLastName("Admin");
        adminUser.setEmail("admin@crm.com");
        adminUser.setPasswordHash("hashed");
        adminUser.setRole(adminRole);
        adminUser.setIsActive(true);
        adminUser.setTokenVersion(0);

        adminPrincipal = CustomUserDetails.from(adminUser);
    }

    @Test
    void updateCompanySettings_normalizesCurrencyAndLogsAudit() {
        CompanySettings existing = new CompanySettings();
        existing.setId(1L);

        CompanySettingsRequest req = new CompanySettingsRequest();
        req.setCompanyName("Acme Corp");
        req.setDefaultCurrency("inr");
        req.setDefaultTimezone("Asia/Kolkata");
        req.setDateFormat("dd-MM-yyyy");
        req.setFiscalYearStartMonth(4);

        when(userRepository.findByIdWithDetails(2L)).thenReturn(Optional.of(adminUser));
        when(companySettingsRepository.findFirstWithDetails()).thenReturn(Optional.of(existing));
        when(companySettingsRepository.save(any(CompanySettings.class))).thenAnswer(inv -> inv.getArgument(0));

        CompanySettingsResponse res = settingsService.updateCompanySettings(req, adminPrincipal, "127.0.0.1");

        assertEquals("INR", res.getDefaultCurrency());
        assertEquals("Acme Corp", res.getCompanyName());
        verify(auditLogService).log(any(), any(), any(), any(), any(), any());
    }

    @Test
    void updateSecurityPolicy_throwsWhenAllowlistEnabledWithoutIpRanges() {
        SecurityPolicyRequest req = new SecurityPolicyRequest();
        req.setIpAllowlistEnabled(true);
        req.setAllowedIpRanges("   ");

        assertThrows(CrmException.class,
                () -> settingsService.updateSecurityPolicy(req, adminPrincipal, "127.0.0.1"));
    }

    @Test
    void triggerManualBackup_createsCompletedSnapshot() {
        when(userRepository.findByIdWithDetails(2L)).thenReturn(Optional.of(adminUser));
        when(userRepository.count()).thenReturn(15L);
        when(backupLogRepository.save(any(SystemBackupLog.class))).thenAnswer(inv -> {
            SystemBackupLog b = inv.getArgument(0);
            b.setId(99L);
            return b;
        });

        TriggerBackupRequest req = new TriggerBackupRequest();
        req.setNotes("Pre-release snapshot");

        SystemBackupResponse res = backupService.triggerManualBackup(req, adminPrincipal, "127.0.0.1");

        assertEquals(BackupStatus.COMPLETED, res.getStatus());
        assertTrue(res.getSnapshotName().startsWith("crm_snapshot_"));
        assertTrue(res.getSizeBytes() > 12_500_000L);
    }
}