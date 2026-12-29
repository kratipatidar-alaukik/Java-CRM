package com.crm.backend.modules.module10_communication_webhooks.entity;

import com.crm.backend.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "communication_webhook_logs")
public class CommunicationWebhookLog extends BaseEntity {

    @Column(name = "provider", nullable = false, length = 40)
    private String provider;

    @Column(name = "event_type", nullable = false, length = 60)
    private String eventType;

    @Column(name = "external_event_id", length = 140, unique = true)
    private String externalEventId;

    @Column(name = "signature_header", length = 255)
    private String signatureHeader;

    @Column(name = "signature_valid", nullable = false)
    private Boolean signatureValid = Boolean.FALSE;

    @Enumerated(EnumType.STRING)
    @Column(name = "processing_status", nullable = false, length = 30)
    private WebhookProcessingStatus processingStatus;

    @Column(name = "payload_json", nullable = false, columnDefinition = "TEXT")
    private String payloadJson;

    @Column(name = "error_detail", length = 500)
    private String errorDetail;
}
