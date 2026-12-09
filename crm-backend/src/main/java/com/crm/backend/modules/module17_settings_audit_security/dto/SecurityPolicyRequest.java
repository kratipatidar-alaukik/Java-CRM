package com.crm.backend.modules.module17_settings_audit_security.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SecurityPolicyRequest {

    @NotNull(message = "Minimum password length is required")
    @Min(value = 8, message = "Minimum password length must be at least 8")
    @Max(value = 64, message = "Minimum password length must not exceed 64")
    private Integer minPasswordLength = 8;

    @NotNull(message = "Password expiry days is required")
    @Min(value = 0, message = "Password expiry days cannot be negative")
    @Max(value = 3650, message = "Password expiry days must not exceed 3650")
    private Integer passwordExpiryDays = 90;

    @NotNull
    private Boolean requireUppercase = true;

    @NotNull
    private Boolean requireLowercase = true;

    @NotNull
    private Boolean requireNumber = true;

    @NotNull
    private Boolean requireSpecialChar = false;

    @NotNull(message = "Max failed login attempts is required")
    @Min(value = 1, message = "Max failed attempts must be at least 1")
    @Max(value = 20, message = "Max failed attempts must not exceed 20")
    private Integer maxFailedLoginAttempts = 5;

    @NotNull(message = "Lockout duration is required")
    @Min(value = 1, message = "Lockout duration must be at least 1 minute")
    @Max(value = 1440, message = "Lockout duration must not exceed 1440 minutes")
    private Integer lockoutDurationMinutes = 15;

    @NotNull(message = "Session timeout is required")
    @Min(value = 5, message = "Session timeout must be at least 5 minutes")
    @Max(value = 43200, message = "Session timeout must not exceed 30 days")
    private Integer sessionTimeoutMinutes = 480;

    @NotNull
    private Boolean enforceTwoFactor = false;

    @NotNull
    private Boolean ipAllowlistEnabled = false;

    @Size(max = 1000, message = "Allowed IP ranges must not exceed 1000 characters")
    private String allowedIpRanges;
}