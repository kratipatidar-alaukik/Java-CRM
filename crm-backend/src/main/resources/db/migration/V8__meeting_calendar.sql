-- ============================================================================
-- V8: Module 8 — Meeting & Calendar Management
-- Target Database: MySQL 8.0.42
-- ============================================================================

CREATE TABLE meetings (
    id                      BIGINT        NOT NULL AUTO_INCREMENT,
    title                   VARCHAR(200)  NOT NULL,
    description             VARCHAR(2000) NULL,
    meeting_type            VARCHAR(30)   NOT NULL DEFAULT 'VIDEO_CALL',
    status                  VARCHAR(30)   NOT NULL DEFAULT 'SCHEDULED',
    start_time              DATETIME(6)   NOT NULL,
    end_time                DATETIME(6)   NOT NULL,
    location                VARCHAR(255)  NULL,
    meeting_link            VARCHAR(500)  NULL,
    agenda                  VARCHAR(2000) NULL,
    outcome_notes           VARCHAR(2000) NULL,
    reminder_minutes_before INT           NULL DEFAULT 15,
    reminder_sent           TINYINT(1)    NOT NULL DEFAULT 0,
    organizer_id            BIGINT        NOT NULL,
    contact_id              BIGINT        NULL,
    lead_id                 BIGINT        NULL,
    deal_id                 BIGINT        NULL,
    created_at              DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at              DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_meetings PRIMARY KEY (id),
    CONSTRAINT fk_meetings_organizer FOREIGN KEY (organizer_id) REFERENCES users (id),
    CONSTRAINT fk_meetings_contact FOREIGN KEY (contact_id) REFERENCES contacts (id) ON DELETE SET NULL,
    INDEX idx_meetings_organizer_id (organizer_id),
    INDEX idx_meetings_status (status),
    INDEX idx_meetings_type (meeting_type),
    INDEX idx_meetings_start_time (start_time),
    INDEX idx_meetings_end_time (end_time),
    INDEX idx_meetings_contact_id (contact_id),
    INDEX idx_meetings_lead_id (lead_id),
    INDEX idx_meetings_deal_id (deal_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE meeting_participants (
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    meeting_id     BIGINT       NOT NULL,
    user_id        BIGINT       NULL,
    contact_id     BIGINT       NULL,
    external_email VARCHAR(180) NULL,
    external_name  VARCHAR(150) NULL,
    rsvp_status    VARCHAR(30)  NOT NULL DEFAULT 'INVITED',
    is_required    TINYINT(1)   NOT NULL DEFAULT 1,
    created_at     DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at     DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_meeting_participants PRIMARY KEY (id),
    CONSTRAINT fk_mp_meeting FOREIGN KEY (meeting_id) REFERENCES meetings (id) ON DELETE CASCADE,
    CONSTRAINT fk_mp_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_mp_contact FOREIGN KEY (contact_id) REFERENCES contacts (id) ON DELETE CASCADE,
    INDEX idx_mp_meeting_id (meeting_id),
    INDEX idx_mp_user_id (user_id),
    INDEX idx_mp_contact_id (contact_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;