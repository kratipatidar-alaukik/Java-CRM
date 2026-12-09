package com.crm.backend.modules.module17_settings_audit_security.service;

import com.crm.backend.common.exception.CrmException;
import com.crm.backend.modules.module01_auth_user_management.entity.User;
import com.crm.backend.modules.module01_auth_user_management.repository.UserRepository;
import com.crm.backend.modules.module01_auth_user_management.service.AuditLogService;
import com.crm.backend.modules.module17_settings_audit_security.dto.CompanySettingsRequest;
import com.crm.backend.modules.module17_settings_audit_security.dto.CompanySettingsResponse;
import com.crm.backend.modules.module17_settings_audit_security.dto.SecurityPolicyRequest;
import com.crm.backend.modules.module17_settings_audit_security.dto.SecurityPolicyResponse;
import com.crm.backend.modules.module17_settings_audit_security.entity.CompanySettings;
import com.crm.backend.modules.module17_settings_audit_security.entity.SecurityPolicy;
import com.crm.backend.modules.module17_settings_audit_security.mapper.SettingsMapper;
import com.crm.backend.modules.module17_settings_audit_security.repository.CompanySettingsRepository;
import com.crm.backend.modules.module17_settings_audit_security.repository.SecurityPolicyRepository;
import com.crm.backend.modules.module17_settings_audit_security.validation.SettingsValidator;
import com.crm.backend.security.principal.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
@RequiredArgsConstructor
public class SystemSettingsService {

    private final CompanySettingsRepository companySettingsRepository;
    private final SecurityPolicyRepository securityPolicyRepository;
    private final UserRepository userRepository;
    private final SettingsMapper settingsMapper;
    private final SettingsValidator settingsValidator;
    private final AuditLogService auditLogService;

    @Transactional
    public CompanySettingsResponse getCompanySettings() {
        CompanySettings settings = companySettingsRepository.findFirstWithDetails()
                .orElseGet(() -> companySettingsRepository.save(new CompanySettings()));
        return settingsMapper.toCompanyResponse(settings);
    }

    @Transactional
    public CompanySettingsResponse updateCompanySettings(
            CompanySettingsRequest request,
            CustomUserDetails actor,
            String ipAddress
    ) {
        settingsValidator.validateCurrencyCode(request.getDefaultCurrency());

        User actorUser = userRepository.findByIdWithDetails(actor.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));

        CompanySettings settings = companySettingsRepository.findFirstWithDetails()
                .orElseGet(CompanySettings::new);

        settings.setCompanyName(request.getCompanyName().trim());
        settings.setLegalName(trimOrNull(request.getLegalName()));
        settings.setDefaultCurrency(request.getDefaultCurrency().trim().toUpperCase(Locale.ROOT));
        settings.setDefaultTimezone(request.getDefaultTimezone().trim());
        settings.setDateFormat(request.getDateFormat().trim());
        settings.setFiscalYearStartMonth(request.getFiscalYearStartMonth());
        settings.setSupportEmail(trimOrNull(request.getSupportEmail()));
        settings.setAdminNotificationEmail(trimOrNull(request.getAdminNotificationEmail()));
        settings.setWebsiteUrl(trimOrNull(request.getWebsiteUrl()));
        settings.setUpdatedBy(actorUser);

        CompanySettings saved = companySettingsRepository.save(settings);
        auditLogService.log(
                actorUser,
                "COMPANY_SETTINGS_UPDATED",
                "CompanySettings",
                saved.getId(),
                "{\"currency\":\"" + saved.getDefaultCurrency() + "\"}",
                ipAddress
        );

        return settingsMapper.toCompanyResponse(saved);
    }

    @Transactional
    public SecurityPolicyResponse getSecurityPolicy() {
        SecurityPolicy policy = securityPolicyRepository.findFirstWithDetails()
                .orElseGet(() -> securityPolicyRepository.save(new SecurityPolicy()));
        return settingsMapper.toSecurityPolicyResponse(policy);
    }

    @Transactional
    public SecurityPolicyResponse updateSecurityPolicy(
            SecurityPolicyRequest request,
            CustomUserDetails actor,
            String ipAddress
    ) {
        settingsValidator.validateSecurityPolicy(request);

        User actorUser = userRepository.findByIdWithDetails(actor.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));

        SecurityPolicy policy = securityPolicyRepository.findFirstWithDetails()
                .orElseGet(SecurityPolicy::new);

        policy.setMinPasswordLength(request.getMinPasswordLength());
        policy.setPasswordExpiryDays(request.getPasswordExpiryDays());
        policy.setRequireUppercase(request.getRequireUppercase());
        policy.setRequireLowercase(request.getRequireLowercase());
        policy.setRequireNumber(request.getRequireNumber());
        policy.setRequireSpecialChar(request.getRequireSpecialChar());
        policy.setMaxFailedLoginAttempts(request.getMaxFailedLoginAttempts());
        policy.setLockoutDurationMinutes(request.getLockoutDurationMinutes());
        policy.setSessionTimeoutMinutes(request.getSessionTimeoutMinutes());
        policy.setEnforceTwoFactor(request.getEnforceTwoFactor());
        policy.setIpAllowlistEnabled(request.getIpAllowlistEnabled());
        policy.setAllowedIpRanges(trimOrNull(request.getAllowedIpRanges()));
        policy.setUpdatedBy(actorUser);

        SecurityPolicy saved = securityPolicyRepository.save(policy);
        auditLogService.log(
                actorUser,
                "SECURITY_POLICY_UPDATED",
                "SecurityPolicy",
                saved.getId(),
                "{\"minPasswordLength\":" + saved.getMinPasswordLength() + ",\"twoFactor\":" + saved.getEnforceTwoFactor() + "}",
                ipAddress
        );

        return settingsMapper.toSecurityPolicyResponse(saved);
    }

    private String trimOrNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}