-- ============================================================================
-- Module 3: Lead Management (Developer A)
-- ============================================================================

CREATE TABLE lead_sources (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(80)  NOT NULL,
    description VARCHAR(255) NULL,
    is_active   TINYINT(1)   NOT NULL DEFAULT 1,
    created_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT uk_lead_sources_name UNIQUE (name)
);

INSERT INTO lead_sources (name, description) VALUES
    ('Website',        'Inbound lead from company website form'),
    ('Referral',       'Referred by an existing customer or partner'),
    ('Social Media',   'LinkedIn, Instagram, Facebook, or X'),
    ('WhatsApp',       'Inbound WhatsApp inquiry'),
    ('Cold Call',      'Outbound sales cold call'),
    ('Email Campaign', 'Response from marketing email campaign'),
    ('Trade Show',     'Conference, expo, or in-person event'),
    ('Other',          'Other lead acquisition channel');

CREATE TABLE leads (
    id                   BIGINT AUTO_INCREMENT PRIMARY KEY,
    first_name           VARCHAR(100) NOT NULL,
    last_name            VARCHAR(100) NOT NULL,
    email                VARCHAR(150) NULL,
    phone                VARCHAR(20)  NULL,
    company_name         VARCHAR(150) NULL,
    job_title            VARCHAR(100) NULL,
    source_id            BIGINT       NULL,
    status               VARCHAR(30)  NOT NULL DEFAULT 'NEW',
    priority             VARCHAR(20)  NOT NULL DEFAULT 'MEDIUM',
    assigned_to_id       BIGINT       NULL,
    created_by_id        BIGINT       NULL,
    notes                TEXT         NULL,
    is_archived          TINYINT(1)   NOT NULL DEFAULT 0,
    converted_company_id BIGINT       NULL,
    converted_contact_id BIGINT       NULL,
    converted_deal_id    BIGINT       NULL,
    converted_at         TIMESTAMP    NULL,
    created_at           TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at           TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT fk_leads_source            FOREIGN KEY (source_id)            REFERENCES lead_sources (id),
    CONSTRAINT fk_leads_assigned_to       FOREIGN KEY (assigned_to_id)       REFERENCES users (id),
    CONSTRAINT fk_leads_created_by        FOREIGN KEY (created_by_id)        REFERENCES users (id),
    CONSTRAINT fk_leads_converted_company FOREIGN KEY (converted_company_id) REFERENCES companies (id)
);

CREATE INDEX idx_leads_email          ON leads (email);
CREATE INDEX idx_leads_phone          ON leads (phone);
CREATE INDEX idx_leads_status         ON leads (status);
CREATE INDEX idx_leads_priority       ON leads (priority);
CREATE INDEX idx_leads_assigned_to    ON leads (assigned_to_id);
CREATE INDEX idx_leads_is_archived    ON leads (is_archived);

CREATE TABLE lead_assignment_history (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    lead_id        BIGINT       NOT NULL,
    from_user_id   BIGINT       NULL,
    to_user_id     BIGINT       NOT NULL,
    assigned_by_id BIGINT       NOT NULL,
    reason         VARCHAR(255) NULL,
    assigned_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_lah_lead        FOREIGN KEY (lead_id)        REFERENCES leads (id) ON DELETE CASCADE,
    CONSTRAINT fk_lah_from_user   FOREIGN KEY (from_user_id)   REFERENCES users (id),
    CONSTRAINT fk_lah_to_user     FOREIGN KEY (to_user_id)     REFERENCES users (id),
    CONSTRAINT fk_lah_assigned_by FOREIGN KEY (assigned_by_id) REFERENCES users (id)
);

CREATE INDEX idx_lah_lead_id ON lead_assignment_history (lead_id);