package com.crm.backend.modules.module17_settings_audit_security.entity;

import com.crm.backend.common.entity.BaseEntity;
import com.crm.backend.modules.module01_auth_user_management.entity.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "security_policies")
public class SecurityPolicy extends BaseEntity {

    @Column(name = "min_password_length", nullable = false)
    private Integer minPasswordLength = 8;

    @Column(name = "password_expiry_days", nullable = false)
    private Integer passwordExpiryDays = 90;

    @Column(name = "require_uppercase", nullable = false)
    private Boolean requireUppercase = true;

    @Column(name = "require_lowercase", nullable = false)
    private Boolean requireLowercase = true;

    @Column(name = "require_number", nullable = false)
    private Boolean requireNumber = true;

    @Column(name = "require_special_char", nullable = false)
    private Boolean requireSpecialChar = false;

    @Column(name = "max_failed_login_attempts", nullable = false)
    private Integer maxFailedLoginAttempts = 5;

    @Column(name = "lockout_duration_minutes", nullable = false)
    private Integer lockoutDurationMinutes = 15;

    @Column(name = "session_timeout_minutes", nullable = false)
    private Integer sessionTimeoutMinutes = 480;

    @Column(name = "enforce_two_factor", nullable = false)
    private Boolean enforceTwoFactor = false;

    @Column(name = "ip_allowlist_enabled", nullable = false)
    private Boolean ipAllowlistEnabled = false;

    @Column(name = "allowed_ip_ranges", length = 1000)
    private String allowedIpRanges;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "updated_by")
    private User updatedBy;
}