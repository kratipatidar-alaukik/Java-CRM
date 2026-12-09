package com.crm.backend.modules.module17_settings_audit_security.validation;

import com.crm.backend.common.exception.CrmException;
import com.crm.backend.modules.module17_settings_audit_security.dto.SecurityPolicyRequest;
import org.springframework.stereotype.Component;

@Component
public class SettingsValidator {

    public void validateCurrencyCode(String currency) {
        if (currency == null || !currency.trim().matches("^[A-Za-z]{3}$")) {
            throw CrmException.badRequest("Currency must be a 3-letter ISO code (e.g. USD, EUR, INR)");
        }
    }

    public void validateSecurityPolicy(SecurityPolicyRequest request) {
        if (Boolean.TRUE.equals(request.getIpAllowlistEnabled())
                && (request.getAllowedIpRanges() == null || request.getAllowedIpRanges().isBlank())) {
            throw CrmException.badRequest("Allowed IP ranges must be provided when IP allowlist is enabled");
        }
    }
}