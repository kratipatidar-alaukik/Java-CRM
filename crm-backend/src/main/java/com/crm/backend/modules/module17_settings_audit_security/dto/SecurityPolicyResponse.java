package com.crm.backend.modules.module17_settings_audit_security.dto;

import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
public class SecurityPolicyResponse {

    private final Long id;
    private final Integer minPasswordLength;
    private final Integer passwordExpiryDays;
    private final Boolean requireUppercase;
    private final Boolean requireLowercase;
    private final Boolean requireNumber;
    private final Boolean requireSpecialChar;
    private final Integer maxFailedLoginAttempts;
    private final Integer lockoutDurationMinutes;
    private final Integer sessionTimeoutMinutes;
    private final Boolean enforceTwoFactor;
    private final Boolean ipAllowlistEnabled;
    private final String allowedIpRanges;
    private final Long updatedById;
    private final String updatedByName;
    private final Instant updatedAt;
}