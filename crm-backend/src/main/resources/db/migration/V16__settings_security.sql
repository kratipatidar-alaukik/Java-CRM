-- ============================================================================
-- V16: Module 17 — System Settings, Security Policies & Backup Snapshots
-- Target Database: MySQL 8.0.42
-- ============================================================================

CREATE TABLE company_settings (
    id                       BIGINT       NOT NULL AUTO_INCREMENT,
    company_name             VARCHAR(180) NOT NULL DEFAULT 'CRM Enterprise Inc.',
    legal_name               VARCHAR(200) NULL,
    default_currency         VARCHAR(10)  NOT NULL DEFAULT 'USD',
    default_timezone         VARCHAR(80)  NOT NULL DEFAULT 'UTC',
    date_format              VARCHAR(30)  NOT NULL DEFAULT 'yyyy-MM-dd',
    fiscal_year_start_month  INT          NOT NULL DEFAULT 1,
    support_email            VARCHAR(180) NULL,
    admin_notification_email VARCHAR(180) NULL,
    website_url              VARCHAR(255) NULL,
    updated_by               BIGINT       NULL,
    created_at               DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at               DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_company_settings PRIMARY KEY (id),
    CONSTRAINT fk_cs_updated_by FOREIGN KEY (updated_by) REFERENCES users (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE security_policies (
    id                        BIGINT        NOT NULL AUTO_INCREMENT,
    min_password_length       INT           NOT NULL DEFAULT 8,
    password_expiry_days      INT           NOT NULL DEFAULT 90,
    require_uppercase         TINYINT(1)    NOT NULL DEFAULT 1,
    require_lowercase         TINYINT(1)    NOT NULL DEFAULT 1,
    require_number            TINYINT(1)    NOT NULL DEFAULT 1,
    require_special_char      TINYINT(1)    NOT NULL DEFAULT 0,
    max_failed_login_attempts INT           NOT NULL DEFAULT 5,
    lockout_duration_minutes  INT           NOT NULL DEFAULT 15,
    session_timeout_minutes   INT           NOT NULL DEFAULT 480,
    enforce_two_factor        TINYINT(1)    NOT NULL DEFAULT 0,
    ip_allowlist_enabled      TINYINT(1)    NOT NULL DEFAULT 0,
    allowed_ip_ranges         VARCHAR(1000) NULL,
    updated_by                BIGINT        NULL,
    created_at                DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at                DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_security_policies PRIMARY KEY (id),
    CONSTRAINT fk_sp_updated_by FOREIGN KEY (updated_by) REFERENCES users (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE system_backups (
    id               BIGINT       NOT NULL AUTO_INCREMENT,
    snapshot_name    VARCHAR(180) NOT NULL,
    trigger_type     VARCHAR(30)  NOT NULL DEFAULT 'MANUAL',
    status           VARCHAR(30)  NOT NULL DEFAULT 'COMPLETED',
    storage_location VARCHAR(500) NULL,
    size_bytes       BIGINT       NOT NULL DEFAULT 0,
    notes            VARCHAR(500) NULL,
    completed_at     DATETIME(6)  NULL,
    triggered_by     BIGINT       NULL,
    created_at       DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at       DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_system_backups PRIMARY KEY (id),
    CONSTRAINT fk_sb_triggered_by FOREIGN KEY (triggered_by) REFERENCES users (id) ON DELETE SET NULL,
    INDEX idx_sb_status (status),
    INDEX idx_sb_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO company_settings (id, company_name, legal_name, default_currency, default_timezone, date_format, fiscal_year_start_month, support_email, admin_notification_email)
VALUES (1, 'CRM Enterprise Global Inc', 'CRM Enterprise Global Inc.', 'USD', 'America/New_York', 'yyyy-MM-dd', 1, 'support@crm.com', 'security@crm.com');

INSERT INTO security_policies (id, min_password_length, password_expiry_days, require_uppercase, require_lowercase, require_number, require_special_char, max_failed_login_attempts, lockout_duration_minutes, session_timeout_minutes, enforce_two_factor, ip_allowlist_enabled)
VALUES (1, 8, 90, 1, 1, 1, 0, 5, 15, 480, 0, 0);