package com.crm.backend.modules.module17_settings_audit_security.controller;

import com.crm.backend.common.dto.ApiResponse;
import com.crm.backend.common.dto.PagedResponse;
import com.crm.backend.modules.module17_settings_audit_security.dto.CompanySettingsRequest;
import com.crm.backend.modules.module17_settings_audit_security.dto.CompanySettingsResponse;
import com.crm.backend.modules.module17_settings_audit_security.dto.SecurityPolicyRequest;
import com.crm.backend.modules.module17_settings_audit_security.dto.SecurityPolicyResponse;
import com.crm.backend.modules.module17_settings_audit_security.dto.SystemBackupResponse;
import com.crm.backend.modules.module17_settings_audit_security.dto.TriggerBackupRequest;
import com.crm.backend.modules.module17_settings_audit_security.service.BackupSnapshotService;
import com.crm.backend.modules.module17_settings_audit_security.service.SystemSettingsService;
import com.crm.backend.security.principal.CustomUserDetails;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/settings")
@RequiredArgsConstructor
@Tag(name = "Settings & Security", description = "Company configuration, password/security compliance policies, and backup snapshots")
public class SettingsController {

    private final SystemSettingsService settingsService;
    private final BackupSnapshotService backupService;

    @GetMapping("/company")
    @Operation(summary = "Get company profile and regional settings")
    public ResponseEntity<ApiResponse<CompanySettingsResponse>> getCompanySettings() {
        return ResponseEntity.ok(ApiResponse.ok(settingsService.getCompanySettings()));
    }

    @PutMapping("/company")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    @Operation(summary = "Update company profile and regional settings")
    public ResponseEntity<ApiResponse<CompanySettingsResponse>> updateCompanySettings(
            @Valid @RequestBody CompanySettingsRequest request,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            HttpServletRequest httpRequest
    ) {
        CompanySettingsResponse updated = settingsService.updateCompanySettings(
                request, currentUser, extractClientIp(httpRequest)
        );
        return ResponseEntity.ok(ApiResponse.ok("Company settings saved successfully", updated));
    }

    @GetMapping("/security-policy")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    @Operation(summary = "Get password and session security policy")
    public ResponseEntity<ApiResponse<SecurityPolicyResponse>> getSecurityPolicy() {
        return ResponseEntity.ok(ApiResponse.ok(settingsService.getSecurityPolicy()));
    }

    @PutMapping("/security-policy")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    @Operation(summary = "Update password and session security policy")
    public ResponseEntity<ApiResponse<SecurityPolicyResponse>> updateSecurityPolicy(
            @Valid @RequestBody SecurityPolicyRequest request,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            HttpServletRequest httpRequest
    ) {
        SecurityPolicyResponse updated = settingsService.updateSecurityPolicy(
                request, currentUser, extractClientIp(httpRequest)
        );
        return ResponseEntity.ok(ApiResponse.ok("Security policy updated successfully", updated));
    }

    @GetMapping("/backups")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    @Operation(summary = "List recorded database backup snapshots")
    public ResponseEntity<ApiResponse<PagedResponse<SystemBackupResponse>>> listBackups(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        Pageable pageable = PageRequest.of(page, Math.min(size, 50));
        return ResponseEntity.ok(ApiResponse.ok(backupService.listBackups(pageable)));
    }

    @PostMapping("/backups")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    @Operation(summary = "Trigger a database snapshot backup")
    public ResponseEntity<ApiResponse<SystemBackupResponse>> triggerBackup(
            @Valid @RequestBody(required = false) TriggerBackupRequest request,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            HttpServletRequest httpRequest
    ) {
        SystemBackupResponse created = backupService.triggerManualBackup(
                request, currentUser, extractClientIp(httpRequest)
        );
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Database snapshot completed", created));
    }

    private String extractClientIp(HttpServletRequest request) {
        String xff = request.getHeader("X-Forwarded-For");
        if (xff != null && !xff.isBlank()) {
            return xff.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}