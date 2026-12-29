-- ============================================================================
-- V20: Module 18 — AI Integration (Lead Scores & AI Interaction Logs)
-- Target Database: MySQL 8.0+
-- Note: Versioned V20 so Flyway remains strictly monotonic after V19.
-- ============================================================================

CREATE TABLE ai_lead_scores (
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    lead_id        BIGINT       NOT NULL,
    score          INT          NOT NULL,
    tier           VARCHAR(20)  NOT NULL,
    factors_json   TEXT         NULL,
    recommendation VARCHAR(1000) NULL,
    provider_mode  VARCHAR(40)  NOT NULL DEFAULT 'CRM_HEURISTIC',
    scored_by_id   BIGINT       NULL,
    created_at     DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at     DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_ai_lead_scores PRIMARY KEY (id),
    CONSTRAINT uq_als_lead_id UNIQUE (lead_id),
    CONSTRAINT fk_als_lead FOREIGN KEY (lead_id) REFERENCES leads (id) ON DELETE CASCADE,
    CONSTRAINT fk_als_scored_by FOREIGN KEY (scored_by_id) REFERENCES users (id) ON DELETE SET NULL,
    INDEX idx_als_tier_score (tier, score)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE ai_interaction_logs (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    user_id       BIGINT       NOT NULL,
    feature_type  VARCHAR(40)  NOT NULL,
    entity_type   VARCHAR(40)  NULL,
    entity_id     BIGINT       NULL,
    prompt_text   TEXT         NOT NULL,
    response_text TEXT         NOT NULL,
    provider_mode VARCHAR(40)  NOT NULL DEFAULT 'CRM_HEURISTIC',
    created_at    DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at    DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_ai_interaction_logs PRIMARY KEY (id),
    CONSTRAINT fk_ail_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    INDEX idx_ail_user_created (user_id, created_at),
    INDEX idx_ail_feature (feature_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
