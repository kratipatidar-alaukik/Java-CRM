-- ============================================================================
-- Module 5: Company Management (Developer A)
-- ============================================================================

CREATE TABLE companies (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    name             VARCHAR(150) NOT NULL,
    industry         VARCHAR(100) NULL,
    website          VARCHAR(255) NULL,
    email            VARCHAR(150) NULL,
    phone            VARCHAR(20)  NULL,
    address          VARCHAR(500) NULL,
    city             VARCHAR(100) NULL,
    country          VARCHAR(100) NULL,
    company_size     VARCHAR(30)  NULL,
    business_details TEXT         NULL,
    owner_id         BIGINT       NULL,
    is_active        TINYINT(1)   NOT NULL DEFAULT 1,
    created_at       TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT uk_companies_name UNIQUE (name),
    CONSTRAINT fk_companies_owner FOREIGN KEY (owner_id) REFERENCES users (id)
);

CREATE INDEX idx_companies_industry ON companies (industry);
CREATE INDEX idx_companies_owner_id ON companies (owner_id);
CREATE INDEX idx_companies_is_active ON companies (is_active);