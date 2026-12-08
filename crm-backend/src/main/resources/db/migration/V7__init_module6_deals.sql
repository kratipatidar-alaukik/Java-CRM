-- ============================================================================
-- Module 6: Deal & Sales Pipeline (Developer A)
-- ============================================================================

CREATE TABLE deals (
    id                  BIGINT AUTO_INCREMENT PRIMARY KEY,
    name                VARCHAR(150)   NOT NULL,
    company_id          BIGINT         NULL,
    contact_id          BIGINT         NULL,
    lead_id             BIGINT         NULL,
    assigned_to_id      BIGINT         NULL,
    created_by_id       BIGINT         NULL,
    stage               VARCHAR(30)    NOT NULL DEFAULT 'NEW',
    amount              DECIMAL(15, 2) NOT NULL DEFAULT 0.00,
    probability         INT            NOT NULL DEFAULT 10,
    expected_close_date DATE           NULL,
    closed_at           TIMESTAMP      NULL,
    lost_reason         VARCHAR(500)   NULL,
    notes               TEXT           NULL,
    is_archived         TINYINT(1)     NOT NULL DEFAULT 0,
    created_at          TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT fk_deals_company     FOREIGN KEY (company_id)     REFERENCES companies (id),
    CONSTRAINT fk_deals_lead        FOREIGN KEY (lead_id)        REFERENCES leads (id),
    CONSTRAINT fk_deals_assigned_to FOREIGN KEY (assigned_to_id) REFERENCES users (id),
    CONSTRAINT fk_deals_created_by  FOREIGN KEY (created_by_id)  REFERENCES users (id)
);

CREATE INDEX idx_deals_stage       ON deals (stage);
CREATE INDEX idx_deals_company_id  ON deals (company_id);
CREATE INDEX idx_deals_assigned_to ON deals (assigned_to_id);
CREATE INDEX idx_deals_is_archived ON deals (is_archived);

CREATE TABLE deal_stage_history (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    deal_id       BIGINT       NOT NULL,
    from_stage    VARCHAR(30)  NULL,
    to_stage      VARCHAR(30)  NOT NULL,
    changed_by_id BIGINT       NOT NULL,
    notes         VARCHAR(500) NULL,
    changed_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_dsh_deal       FOREIGN KEY (deal_id)       REFERENCES deals (id) ON DELETE CASCADE,
    CONSTRAINT fk_dsh_changed_by FOREIGN KEY (changed_by_id) REFERENCES users (id)
);

CREATE INDEX idx_dsh_deal_id ON deal_stage_history (deal_id);