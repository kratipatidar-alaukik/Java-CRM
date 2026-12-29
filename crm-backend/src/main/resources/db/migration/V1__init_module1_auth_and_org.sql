-- ============================================================================
-- V1: Module 1 — Authentication, RBAC, 4-Level User Hierarchy, Teams & Audit
-- Target Database: MySQL 8.0.42
-- ============================================================================

-- 1. Roles (Fixed 4-level company hierarchy)
CREATE TABLE roles (
    id              BIGINT       NOT NULL AUTO_INCREMENT,
    name            VARCHAR(50)  NOT NULL,
    hierarchy_level INT          NOT NULL,
    description     VARCHAR(255) NULL,
    created_at      DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at      DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_roles PRIMARY KEY (id),
    CONSTRAINT uk_roles_name UNIQUE (name),
    CONSTRAINT uk_roles_hierarchy_level UNIQUE (hierarchy_level)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 2. Permissions (Granular capability codes)
CREATE TABLE permissions (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    code        VARCHAR(100) NOT NULL,
    module_name VARCHAR(50)  NOT NULL,
    description VARCHAR(255) NULL,
    created_at  DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at  DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_permissions PRIMARY KEY (id),
    CONSTRAINT uk_permissions_code UNIQUE (code),
    INDEX idx_permissions_module (module_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 3. Role-Permission Join Table
CREATE TABLE role_permissions (
    role_id       BIGINT NOT NULL,
    permission_id BIGINT NOT NULL,
    CONSTRAINT pk_role_permissions PRIMARY KEY (role_id, permission_id),
    CONSTRAINT fk_rp_role FOREIGN KEY (role_id) REFERENCES roles (id) ON DELETE CASCADE,
    CONSTRAINT fk_rp_permission FOREIGN KEY (permission_id) REFERENCES permissions (id) ON DELETE CASCADE,
    INDEX idx_rp_permission_id (permission_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 4. Teams (Created before users FKs are added below to resolve circular reference)
CREATE TABLE teams (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    name         VARCHAR(100) NOT NULL,
    description  VARCHAR(500) NULL,
    admin_id     BIGINT       NULL,
    team_lead_id BIGINT       NULL,
    is_active    TINYINT(1)   NOT NULL DEFAULT 1,
    created_at   DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at   DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_teams PRIMARY KEY (id),
    CONSTRAINT uk_teams_name UNIQUE (name),
    INDEX idx_teams_admin_id (admin_id),
    INDEX idx_teams_lead_id (team_lead_id),
    INDEX idx_teams_is_active (is_active)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 5. Users (4-level reporting hierarchy via manager_id and team_id)
CREATE TABLE users (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    first_name    VARCHAR(100) NOT NULL,
    last_name     VARCHAR(100) NOT NULL,
    email         VARCHAR(150) NOT NULL,
    phone         VARCHAR(20)  NULL,
    password_hash VARCHAR(255) NOT NULL,
    role_id       BIGINT       NOT NULL,
    manager_id    BIGINT       NULL,
    team_id       BIGINT       NULL,
    is_active     TINYINT(1)   NOT NULL DEFAULT 1,
    token_version INT          NOT NULL DEFAULT 0,
    last_login_at DATETIME(6)  NULL,
    created_by    BIGINT       NULL,
    created_at    DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at    DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_users PRIMARY KEY (id),
    CONSTRAINT uk_users_email UNIQUE (email),
    CONSTRAINT fk_users_role FOREIGN KEY (role_id) REFERENCES roles (id),
    CONSTRAINT fk_users_manager FOREIGN KEY (manager_id) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT fk_users_team FOREIGN KEY (team_id) REFERENCES teams (id) ON DELETE SET NULL,
    CONSTRAINT fk_users_created_by FOREIGN KEY (created_by) REFERENCES users (id) ON DELETE SET NULL,
    INDEX idx_users_role_id (role_id),
    INDEX idx_users_manager_id (manager_id),
    INDEX idx_users_team_id (team_id),
    INDEX idx_users_is_active (is_active)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Resolve circular FK: teams.admin_id and teams.team_lead_id -> users.id
ALTER TABLE teams
    ADD CONSTRAINT fk_teams_admin FOREIGN KEY (admin_id) REFERENCES users (id) ON DELETE SET NULL,
    ADD CONSTRAINT fk_teams_team_lead FOREIGN KEY (team_lead_id) REFERENCES users (id) ON DELETE SET NULL;

-- 6. Password Reset Tokens (Stores SHA-256 hash of token, never raw token)
CREATE TABLE password_reset_tokens (
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    user_id    BIGINT       NOT NULL,
    token_hash VARCHAR(255) NOT NULL,
    expires_at DATETIME(6)  NOT NULL,
    used_at    DATETIME(6)  NULL,
    created_at DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_password_reset_tokens PRIMARY KEY (id),
    CONSTRAINT uk_prt_token_hash UNIQUE (token_hash),
    CONSTRAINT fk_prt_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    INDEX idx_prt_user_id (user_id),
    INDEX idx_prt_expires_at (expires_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 7. Login History (Tracks both successful and failed authentication attempts)
CREATE TABLE login_history (
    id              BIGINT       NOT NULL AUTO_INCREMENT,
    user_id         BIGINT       NULL,
    email_attempted VARCHAR(150) NOT NULL,
    status          VARCHAR(30)  NOT NULL,
    ip_address      VARCHAR(45)  NULL,
    user_agent      VARCHAR(500) NULL,
    failure_reason  VARCHAR(255) NULL,
    logged_in_at    DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_login_history PRIMARY KEY (id),
    CONSTRAINT fk_lh_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE SET NULL,
    INDEX idx_lh_user_id (user_id),
    INDEX idx_lh_status (status),
    INDEX idx_lh_logged_in_at (logged_in_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 8. Audit Logs (Accountability trail for security & user management actions)
CREATE TABLE audit_logs (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    actor_user_id BIGINT       NULL,
    action        VARCHAR(100) NOT NULL,
    entity_type   VARCHAR(100) NOT NULL,
    entity_id     BIGINT       NULL,
    details       TEXT         NULL,
    ip_address    VARCHAR(45)  NULL,
    created_at    DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_audit_logs PRIMARY KEY (id),
    CONSTRAINT fk_audit_actor FOREIGN KEY (actor_user_id) REFERENCES users (id) ON DELETE SET NULL,
    INDEX idx_audit_actor_id (actor_user_id),
    INDEX idx_audit_entity (entity_type, entity_id),
    INDEX idx_audit_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- Seed Data: 4 Hierarchy Roles & Baseline Module 1 Permissions
-- ============================================================================

INSERT INTO roles (name, hierarchy_level, description) VALUES
    ('SUPER_ADMIN', 1, 'Controls the complete CRM and manages Admins'),
    ('ADMIN',       2, 'Manages assigned Team Leads and their teams'),
    ('TEAM_LEAD',   3, 'Manages assigned Employees and their work'),
    ('EMPLOYEE',    4, 'Handles assigned leads, contacts, deals, tasks, and follow-ups');

INSERT INTO permissions (code, module_name, description) VALUES
    ('USER_CREATE',         'USER_MANAGEMENT', 'Create subordinate user accounts'),
    ('USER_READ',           'USER_MANAGEMENT', 'View user accounts within hierarchy scope'),
    ('USER_UPDATE',         'USER_MANAGEMENT', 'Update subordinate user accounts'),
    ('USER_STATUS_UPDATE',  'USER_MANAGEMENT', 'Activate or deactivate subordinate user accounts'),
    ('TEAM_CREATE',         'TEAM_MANAGEMENT', 'Create teams'),
    ('TEAM_READ',           'TEAM_MANAGEMENT', 'View teams within hierarchy scope'),
    ('TEAM_UPDATE',         'TEAM_MANAGEMENT', 'Update team details and leadership'),
    ('TEAM_MANAGE_MEMBERS', 'TEAM_MANAGEMENT', 'Assign or remove team members'),
    ('ROLE_READ',           'SECURITY',        'View roles and assigned permissions'),
    ('PERMISSION_MANAGE',   'SECURITY',        'Modify permissions assigned to roles'),
    ('LOGIN_HISTORY_READ',  'SECURITY',        'View login history records'),
    ('AUDIT_READ',          'SECURITY',        'View system audit logs'),
    ('DATA_IMPORT',         'DATA_GOVERNANCE', 'Import CRM records in bulk'),
    ('DATA_EXPORT',         'DATA_GOVERNANCE', 'Export CRM records and reports');

-- SUPER_ADMIN: All permissions
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
CROSS JOIN permissions p
WHERE r.name = 'SUPER_ADMIN';

-- ADMIN: Manages Team Leads/Employees, Teams, Security logs, Data Import/Export
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN (
    'USER_CREATE', 'USER_READ', 'USER_UPDATE', 'USER_STATUS_UPDATE',
    'TEAM_CREATE', 'TEAM_READ', 'TEAM_UPDATE', 'TEAM_MANAGE_MEMBERS',
    'ROLE_READ', 'LOGIN_HISTORY_READ', 'AUDIT_READ',
    'DATA_IMPORT', 'DATA_EXPORT'
)
WHERE r.name = 'ADMIN';

-- TEAM_LEAD: Manages Employees, Team membership, Login history, Data Export
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN (
    'USER_CREATE', 'USER_READ', 'USER_UPDATE', 'USER_STATUS_UPDATE',
    'TEAM_READ', 'TEAM_MANAGE_MEMBERS',
    'ROLE_READ', 'LOGIN_HISTORY_READ',
    'DATA_EXPORT'
)
WHERE r.name = 'TEAM_LEAD';

-- EMPLOYEE: View own profile/team/roles (data access scoped to assigned records)
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN (
    'USER_READ', 'TEAM_READ', 'ROLE_READ'
)
WHERE r.name = 'EMPLOYEE';