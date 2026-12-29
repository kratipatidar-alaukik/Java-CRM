-- ============================================================================
-- V15: Module 12 — Customer Support & Ticket Management
-- Target Database: MySQL 8.0.42
-- ============================================================================

CREATE TABLE support_tickets (
    id                 BIGINT        NOT NULL AUTO_INCREMENT,
    ticket_number      VARCHAR(40)   NOT NULL,
    subject            VARCHAR(220)  NOT NULL,
    description        VARCHAR(4000) NULL,
    category           VARCHAR(40)   NOT NULL DEFAULT 'GENERAL',
    priority           VARCHAR(30)   NOT NULL DEFAULT 'MEDIUM',
    status             VARCHAR(30)   NOT NULL DEFAULT 'OPEN',
    source             VARCHAR(30)   NOT NULL DEFAULT 'PORTAL',
    sla_due_at         DATETIME(6)   NULL,
    first_responded_at DATETIME(6)   NULL,
    resolved_at        DATETIME(6)   NULL,
    closed_at          DATETIME(6)   NULL,
    resolution_notes   VARCHAR(2000) NULL,
    contact_id         BIGINT        NULL,
    company_id         BIGINT        NULL,
    deal_id            BIGINT        NULL,
    assigned_to        BIGINT        NULL,
    created_by         BIGINT        NOT NULL,
    created_at         DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at         DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_support_tickets PRIMARY KEY (id),
    CONSTRAINT uk_st_ticket_number UNIQUE (ticket_number),
    CONSTRAINT fk_st_contact FOREIGN KEY (contact_id) REFERENCES contacts (id) ON DELETE SET NULL,
    CONSTRAINT fk_st_assigned_to FOREIGN KEY (assigned_to) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT fk_st_created_by FOREIGN KEY (created_by) REFERENCES users (id),
    INDEX idx_st_status (status),
    INDEX idx_st_priority (priority),
    INDEX idx_st_category (category),
    INDEX idx_st_assigned_to (assigned_to),
    INDEX idx_st_contact_id (contact_id),
    INDEX idx_st_sla_due_at (sla_due_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE ticket_comments (
    id          BIGINT        NOT NULL AUTO_INCREMENT,
    ticket_id   BIGINT        NOT NULL,
    author_id   BIGINT        NOT NULL,
    body        VARCHAR(2500) NOT NULL,
    is_internal TINYINT(1)    NOT NULL DEFAULT 0,
    created_at  DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at  DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_ticket_comments PRIMARY KEY (id),
    CONSTRAINT fk_tc_ticket FOREIGN KEY (ticket_id) REFERENCES support_tickets (id) ON DELETE CASCADE,
    CONSTRAINT fk_tc_author FOREIGN KEY (author_id) REFERENCES users (id),
    INDEX idx_tc_ticket_id (ticket_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
