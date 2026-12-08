-- ============================================================================
-- Module 15: Notification Management (Developer A)
-- ============================================================================

CREATE TABLE notifications (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id     BIGINT       NOT NULL,
    title       VARCHAR(150) NOT NULL,
    message     VARCHAR(500) NOT NULL,
    type        VARCHAR(40)  NOT NULL,
    entity_type VARCHAR(60)  NULL,
    entity_id   BIGINT       NULL,
    is_read     TINYINT(1)   NOT NULL DEFAULT 0,
    read_at     TIMESTAMP    NULL,
    created_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_notifications_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE INDEX idx_notifications_user_read    ON notifications (user_id, is_read);
CREATE INDEX idx_notifications_user_created ON notifications (user_id, created_at);