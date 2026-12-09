-- ============================================================================
-- V14: Module 11 — Marketing & Campaign Management
-- Target Database: MySQL 8.0.42
-- ============================================================================

CREATE TABLE campaigns (
    id               BIGINT         NOT NULL AUTO_INCREMENT,
    name             VARCHAR(180)   NOT NULL,
    description      VARCHAR(2000)  NULL,
    campaign_type    VARCHAR(30)    NOT NULL DEFAULT 'EMAIL',
    status           VARCHAR(30)    NOT NULL DEFAULT 'DRAFT',
    subject_line     VARCHAR(250)   NULL,
    content_body     VARCHAR(4000)  NULL,
    start_date       DATETIME(6)    NULL,
    end_date         DATETIME(6)    NULL,
    budget_amount    DECIMAL(15, 2) NOT NULL DEFAULT 0.00,
    actual_cost      DECIMAL(15, 2) NOT NULL DEFAULT 0.00,
    expected_revenue DECIMAL(15, 2) NOT NULL DEFAULT 0.00,
    owner_id         BIGINT         NOT NULL,
    created_by       BIGINT         NOT NULL,
    created_at       DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at       DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_campaigns PRIMARY KEY (id),
    CONSTRAINT uk_campaigns_name UNIQUE (name),
    CONSTRAINT fk_campaigns_owner FOREIGN KEY (owner_id) REFERENCES users (id),
    CONSTRAINT fk_campaigns_created_by FOREIGN KEY (created_by) REFERENCES users (id),
    INDEX idx_campaigns_status (status),
    INDEX idx_campaigns_type (campaign_type),
    INDEX idx_campaigns_owner_id (owner_id),
    INDEX idx_campaigns_start_date (start_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE campaign_members (
    id              BIGINT       NOT NULL AUTO_INCREMENT,
    campaign_id     BIGINT       NOT NULL,
    contact_id      BIGINT       NULL,
    lead_id         BIGINT       NULL,
    recipient_name  VARCHAR(150) NULL,
    recipient_email VARCHAR(180) NULL,
    recipient_phone VARCHAR(30)  NULL,
    member_status   VARCHAR(30)  NOT NULL DEFAULT 'TARGETED',
    sent_at         DATETIME(6)  NULL,
    responded_at    DATETIME(6)  NULL,
    notes           VARCHAR(500) NULL,
    created_at      DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at      DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_campaign_members PRIMARY KEY (id),
    CONSTRAINT fk_cm_campaign FOREIGN KEY (campaign_id) REFERENCES campaigns (id) ON DELETE CASCADE,
    CONSTRAINT fk_cm_contact FOREIGN KEY (contact_id) REFERENCES contacts (id) ON DELETE SET NULL,
    INDEX idx_cm_campaign_id (campaign_id),
    INDEX idx_cm_contact_id (contact_id),
    INDEX idx_cm_lead_id (lead_id),
    INDEX idx_cm_status (member_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;