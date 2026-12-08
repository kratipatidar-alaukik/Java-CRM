-- ============================================================================
-- Module 19: Workflow Automation (Developer A)
-- ============================================================================

CREATE TABLE workflow_rules (
    id                    BIGINT AUTO_INCREMENT PRIMARY KEY,
    name                  VARCHAR(150) NOT NULL,
    description           VARCHAR(500) NULL,
    trigger_type          VARCHAR(40)  NOT NULL,
    condition_field       VARCHAR(60)  NULL,
    condition_value       VARCHAR(150) NULL,
    action_type           VARCHAR(40)  NOT NULL,
    action_target_user_id BIGINT       NULL,
    action_message        VARCHAR(500) NULL,
    is_active             TINYINT(1)   NOT NULL DEFAULT 1,
    created_by_id         BIGINT       NULL,
    created_at            TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at            TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT fk_wr_target_user FOREIGN KEY (action_target_user_id) REFERENCES users (id),
    CONSTRAINT fk_wr_created_by  FOREIGN KEY (created_by_id)         REFERENCES users (id)
);

CREATE INDEX idx_wr_trigger_active ON workflow_rules (trigger_type, is_active);

CREATE TABLE workflow_execution_logs (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    rule_id      BIGINT       NOT NULL,
    trigger_type VARCHAR(40)  NOT NULL,
    entity_type  VARCHAR(60)  NOT NULL,
    entity_id    BIGINT       NULL,
    status       VARCHAR(20)  NOT NULL,
    details      VARCHAR(500) NULL,
    executed_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_wel_rule FOREIGN KEY (rule_id) REFERENCES workflow_rules (id) ON DELETE CASCADE
);

CREATE INDEX idx_wel_rule_id ON workflow_execution_logs (rule_id);