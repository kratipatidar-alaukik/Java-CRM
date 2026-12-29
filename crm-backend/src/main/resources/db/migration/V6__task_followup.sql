-- ============================================================================
-- V6: Module 7 — Task & Follow-up Management
-- Target Database: MySQL 8.0.42
-- ============================================================================

CREATE TABLE tasks (
    id           BIGINT        NOT NULL AUTO_INCREMENT,
    title        VARCHAR(200)  NOT NULL,
    description  VARCHAR(1500) NULL,
    assignee_id  BIGINT        NOT NULL,
    created_by   BIGINT        NOT NULL,
    lead_id      BIGINT        NULL,
    contact_id   BIGINT        NULL,
    deal_id      BIGINT        NULL,
    status       VARCHAR(30)   NOT NULL DEFAULT 'PENDING',
    priority     VARCHAR(30)   NOT NULL DEFAULT 'MEDIUM',
    due_date     DATETIME(6)   NOT NULL,
    completed_at DATETIME(6)   NULL,
    created_at   DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at   DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_tasks PRIMARY KEY (id),
    CONSTRAINT fk_tasks_assignee FOREIGN KEY (assignee_id) REFERENCES users (id),
    CONSTRAINT fk_tasks_created_by FOREIGN KEY (created_by) REFERENCES users (id),
    CONSTRAINT fk_tasks_contact FOREIGN KEY (contact_id) REFERENCES contacts (id) ON DELETE SET NULL,
    INDEX idx_tasks_assignee_id (assignee_id),
    INDEX idx_tasks_status (status),
    INDEX idx_tasks_priority (priority),
    INDEX idx_tasks_due_date (due_date),
    INDEX idx_tasks_lead_id (lead_id),
    INDEX idx_tasks_contact_id (contact_id),
    INDEX idx_tasks_deal_id (deal_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE follow_ups (
    id           BIGINT        NOT NULL AUTO_INCREMENT,
    type         VARCHAR(30)   NOT NULL,
    notes        VARCHAR(1500) NULL,
    scheduled_at DATETIME(6)   NOT NULL,
    completed_at DATETIME(6)   NULL,
    lead_id      BIGINT        NULL,
    contact_id   BIGINT        NULL,
    deal_id      BIGINT        NULL,
    assigned_to  BIGINT        NOT NULL,
    created_by   BIGINT        NOT NULL,
    created_at   DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at   DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_follow_ups PRIMARY KEY (id),
    CONSTRAINT fk_follow_ups_assigned_to FOREIGN KEY (assigned_to) REFERENCES users (id),
    CONSTRAINT fk_follow_ups_created_by FOREIGN KEY (created_by) REFERENCES users (id),
    CONSTRAINT fk_follow_ups_contact FOREIGN KEY (contact_id) REFERENCES contacts (id) ON DELETE SET NULL,
    INDEX idx_fu_assigned_to (assigned_to),
    INDEX idx_fu_scheduled_at (scheduled_at),
    INDEX idx_fu_lead_id (lead_id),
    INDEX idx_fu_contact_id (contact_id),
    INDEX idx_fu_deal_id (deal_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;