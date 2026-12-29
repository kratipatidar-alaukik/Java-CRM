package com.crm.backend.modules.module10_communication_webhooks.dto;

import com.crm.backend.modules.module10_communication_webhooks.entity.WebhookProcessingStatus;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
public class WebhookLogResponse {

    private final Long id;
    private final String provider;
    private final String eventType;
    private final String externalEventId;
    private final Boolean signatureValid;
    private final WebhookProcessingStatus processingStatus;
    private final String errorDetail;
    private final Instant createdAt;
}
