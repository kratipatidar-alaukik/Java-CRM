-- ============================================================================
-- V2: Module 4 — Contact Management
-- Target Database: MySQL 8.0.42
-- ============================================================================

CREATE TABLE contacts (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    first_name   VARCHAR(100) NOT NULL,
    last_name    VARCHAR(100) NOT NULL,
    email        VARCHAR(150) NOT NULL,
    phone        VARCHAR(20)  NULL,
    designation  VARCHAR(120) NULL,
    company_id   BIGINT       NULL,
    company_name VARCHAR(150) NULL,
    notes        VARCHAR(1000) NULL,
    owner_id     BIGINT       NOT NULL,
    created_by   BIGINT       NOT NULL,
    is_archived  TINYINT(1)   NOT NULL DEFAULT 0,
    created_at   DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at   DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_contacts PRIMARY KEY (id),
    CONSTRAINT uk_contacts_email UNIQUE (email),
    CONSTRAINT fk_contacts_owner FOREIGN KEY (owner_id) REFERENCES users (id),
    CONSTRAINT fk_contacts_created_by FOREIGN KEY (created_by) REFERENCES users (id),
    INDEX idx_contacts_company_id (company_id),
    INDEX idx_contacts_owner_id (owner_id),
    INDEX idx_contacts_phone (phone),
    INDEX idx_contacts_is_archived (is_archived)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;