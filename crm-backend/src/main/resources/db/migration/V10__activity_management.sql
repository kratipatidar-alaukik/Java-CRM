-- ============================================================================
-- V10: Module 9 — Activity Management & Unified Timeline
-- Target Database: MySQL 8.0.42
-- ============================================================================

CREATE TABLE activities (
    id               BIGINT        NOT NULL AUTO_INCREMENT,
    activity_type    VARCHAR(30)   NOT NULL,
    direction        VARCHAR(20)   NULL,
    subject          VARCHAR(250)  NOT NULL,
    description      VARCHAR(3000) NULL,
    outcome          VARCHAR(120)  NULL,
    duration_minutes INT           NULL,
    occurred_at      DATETIME(6)   NOT NULL,
    is_pinned        TINYINT(1)    NOT NULL DEFAULT 0,
    contact_id       BIGINT        NULL,
    company_id       BIGINT        NULL,
    lead_id          BIGINT        NULL,
    deal_id          BIGINT        NULL,
    task_id          BIGINT        NULL,
    meeting_id       BIGINT        NULL,
    performed_by     BIGINT        NOT NULL,
    created_at       DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at       DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_activities PRIMARY KEY (id),
    CONSTRAINT fk_activities_contact FOREIGN KEY (contact_id) REFERENCES contacts (id) ON DELETE SET NULL,
    CONSTRAINT fk_activities_task FOREIGN KEY (task_id) REFERENCES tasks (id) ON DELETE SET NULL,
    CONSTRAINT fk_activities_meeting FOREIGN KEY (meeting_id) REFERENCES meetings (id) ON DELETE SET NULL,
    CONSTRAINT fk_activities_performed_by FOREIGN KEY (performed_by) REFERENCES users (id),
    INDEX idx_activities_type (activity_type),
    INDEX idx_activities_occurred_at (occurred_at),
    INDEX idx_activities_contact_id (contact_id),
    INDEX idx_activities_company_id (company_id),
    INDEX idx_activities_lead_id (lead_id),
    INDEX idx_activities_deal_id (deal_id),
    INDEX idx_activities_performed_by (performed_by)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE activity_comments (
    id          BIGINT        NOT NULL AUTO_INCREMENT,
    activity_id BIGINT        NOT NULL,
    author_id   BIGINT        NOT NULL,
    body        VARCHAR(1500) NOT NULL,
    created_at  DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at  DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_activity_comments PRIMARY KEY (id),
    CONSTRAINT fk_ac_activity FOREIGN KEY (activity_id) REFERENCES activities (id) ON DELETE CASCADE,
    CONSTRAINT fk_ac_author FOREIGN KEY (author_id) REFERENCES users (id),
    INDEX idx_ac_activity_id (activity_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;