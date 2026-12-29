-- ============================================================================
-- V21: Module 10 — Omnichannel Communication & Webhooks
-- Target Database: MySQL 8.0+
-- ============================================================================

CREATE TABLE communication_messages (
    id                      BIGINT       NOT NULL AUTO_INCREMENT,
    channel                 VARCHAR(30)  NOT NULL,
    direction               VARCHAR(20)  NOT NULL,
    status                  VARCHAR(20)  NOT NULL,
    recipient_address       VARCHAR(180) NOT NULL,
    sender_address          VARCHAR(180) NULL,
    subject                 VARCHAR(255) NULL,
    body                    TEXT         NOT NULL,
    duration_seconds        INT          NULL,
    provider_message_id     VARCHAR(140) NULL,
    idempotency_key         VARCHAR(140) NULL,
    webhook_signature_valid TINYINT(1)   NULL,
    error_message           VARCHAR(500) NULL,
    contact_id              BIGINT       NULL,
    lead_id                 BIGINT       NULL,
    deal_id                 BIGINT       NULL,
    assigned_to_id          BIGINT       NULL,
    sent_by_id              BIGINT       NULL,
    dispatched_at           DATETIME(6)  NULL,
    delivered_at            DATETIME(6)  NULL,
    read_at                 DATETIME(6)  NULL,
    created_at              DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at              DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_communication_messages PRIMARY KEY (id),
    CONSTRAINT uq_cm_provider_msg_id UNIQUE (provider_message_id),
    CONSTRAINT uq_cm_idempotency_key UNIQUE (idempotency_key),
    CONSTRAINT fk_comm_msg_contact FOREIGN KEY (contact_id) REFERENCES contacts (id) ON DELETE SET NULL,
    CONSTRAINT fk_comm_msg_lead FOREIGN KEY (lead_id) REFERENCES leads (id) ON DELETE SET NULL,
    CONSTRAINT fk_comm_msg_deal FOREIGN KEY (deal_id) REFERENCES deals (id) ON DELETE SET NULL,
    CONSTRAINT fk_comm_msg_assigned_to FOREIGN KEY (assigned_to_id) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT fk_comm_msg_sent_by FOREIGN KEY (sent_by_id) REFERENCES users (id) ON DELETE SET NULL,
    INDEX idx_cm_channel_status (channel, status),
    INDEX idx_cm_direction_created (direction, created_at),
    INDEX idx_cm_contact (contact_id),
    INDEX idx_cm_assigned (assigned_to_id),
    INDEX idx_cm_recipient (recipient_address)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE communication_webhook_logs (
    id                BIGINT       NOT NULL AUTO_INCREMENT,
    provider          VARCHAR(40)  NOT NULL,
    event_type        VARCHAR(60)  NOT NULL,
    external_event_id VARCHAR(140) NULL,
    signature_header  VARCHAR(255) NULL,
    signature_valid   TINYINT(1)   NOT NULL DEFAULT 0,
    processing_status VARCHAR(30)  NOT NULL,
    payload_json      TEXT         NOT NULL,
    error_detail      VARCHAR(500) NULL,
    created_at        DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at        DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_communication_webhook_logs PRIMARY KEY (id),
    CONSTRAINT uq_cwl_external_event UNIQUE (external_event_id),
    INDEX idx_cwl_provider_status (provider, processing_status),
    INDEX idx_cwl_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
