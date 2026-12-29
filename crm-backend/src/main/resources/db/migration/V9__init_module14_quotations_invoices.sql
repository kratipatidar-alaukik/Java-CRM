-- ============================================================================
-- Module 14: Quotation & Invoice Management (Developer A)
-- ============================================================================

CREATE TABLE quotations (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    quotation_number VARCHAR(50)    NOT NULL,
    company_id       BIGINT         NULL,
    contact_id       BIGINT         NULL,
    deal_id          BIGINT         NULL,
    created_by_id    BIGINT         NULL,
    status           VARCHAR(30)    NOT NULL DEFAULT 'DRAFT',
    subtotal         DECIMAL(15, 2) NOT NULL DEFAULT 0.00,
    discount_amount  DECIMAL(15, 2) NOT NULL DEFAULT 0.00,
    tax_amount       DECIMAL(15, 2) NOT NULL DEFAULT 0.00,
    total_amount     DECIMAL(15, 2) NOT NULL DEFAULT 0.00,
    valid_until      DATE           NULL,
    notes            TEXT           NULL,
    created_at       TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT uk_quotations_number UNIQUE (quotation_number),
    CONSTRAINT fk_quotations_company    FOREIGN KEY (company_id)    REFERENCES companies (id),
    CONSTRAINT fk_quotations_deal       FOREIGN KEY (deal_id)       REFERENCES deals (id),
    CONSTRAINT fk_quotations_created_by FOREIGN KEY (created_by_id) REFERENCES users (id)
);

CREATE INDEX idx_quotations_status     ON quotations (status);
CREATE INDEX idx_quotations_company_id ON quotations (company_id);
CREATE INDEX idx_quotations_deal_id    ON quotations (deal_id);

CREATE TABLE quotation_items (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    quotation_id    BIGINT         NOT NULL,
    product_id      BIGINT         NULL,
    item_name       VARCHAR(150)   NOT NULL,
    description     VARCHAR(500)   NULL,
    quantity        INT            NOT NULL DEFAULT 1,
    unit_price      DECIMAL(15, 2) NOT NULL DEFAULT 0.00,
    tax_rate        DECIMAL(5, 2)  NOT NULL DEFAULT 0.00,
    discount_amount DECIMAL(15, 2) NOT NULL DEFAULT 0.00,
    line_total      DECIMAL(15, 2) NOT NULL DEFAULT 0.00,

    CONSTRAINT fk_qi_quotation FOREIGN KEY (quotation_id) REFERENCES quotations (id) ON DELETE CASCADE
);

CREATE INDEX idx_qi_quotation_id ON quotation_items (quotation_id);

CREATE TABLE invoices (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    invoice_number  VARCHAR(50)    NOT NULL,
    quotation_id    BIGINT         NULL,
    company_id      BIGINT         NULL,
    contact_id      BIGINT         NULL,
    deal_id         BIGINT         NULL,
    created_by_id   BIGINT         NULL,
    status          VARCHAR(30)    NOT NULL DEFAULT 'DRAFT',
    subtotal        DECIMAL(15, 2) NOT NULL DEFAULT 0.00,
    discount_amount DECIMAL(15, 2) NOT NULL DEFAULT 0.00,
    tax_amount      DECIMAL(15, 2) NOT NULL DEFAULT 0.00,
    total_amount    DECIMAL(15, 2) NOT NULL DEFAULT 0.00,
    amount_paid     DECIMAL(15, 2) NOT NULL DEFAULT 0.00,
    amount_due      DECIMAL(15, 2) NOT NULL DEFAULT 0.00,
    issue_date      DATE           NULL,
    due_date        DATE           NULL,
    paid_at         TIMESTAMP      NULL,
    notes           TEXT           NULL,
    created_at      TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT uk_invoices_number     UNIQUE (invoice_number),
    CONSTRAINT fk_invoices_quotation  FOREIGN KEY (quotation_id)  REFERENCES quotations (id),
    CONSTRAINT fk_invoices_company    FOREIGN KEY (company_id)    REFERENCES companies (id),
    CONSTRAINT fk_invoices_deal       FOREIGN KEY (deal_id)       REFERENCES deals (id),
    CONSTRAINT fk_invoices_created_by FOREIGN KEY (created_by_id) REFERENCES users (id)
);

CREATE INDEX idx_invoices_status     ON invoices (status);
CREATE INDEX idx_invoices_company_id ON invoices (company_id);
CREATE INDEX idx_invoices_due_date   ON invoices (due_date);

CREATE TABLE invoice_items (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    invoice_id      BIGINT         NOT NULL,
    product_id      BIGINT         NULL,
    item_name       VARCHAR(150)   NOT NULL,
    description     VARCHAR(500)   NULL,
    quantity        INT            NOT NULL DEFAULT 1,
    unit_price      DECIMAL(15, 2) NOT NULL DEFAULT 0.00,
    tax_rate        DECIMAL(5, 2)  NOT NULL DEFAULT 0.00,
    discount_amount DECIMAL(15, 2) NOT NULL DEFAULT 0.00,
    line_total      DECIMAL(15, 2) NOT NULL DEFAULT 0.00,

    CONSTRAINT fk_ii_invoice FOREIGN KEY (invoice_id) REFERENCES invoices (id) ON DELETE CASCADE
);

CREATE INDEX idx_ii_invoice_id ON invoice_items (invoice_id);