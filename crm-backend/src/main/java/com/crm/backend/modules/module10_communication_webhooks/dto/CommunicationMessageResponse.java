package com.crm.backend.modules.module10_communication_webhooks.dto;

import com.crm.backend.modules.module10_communication_webhooks.entity.CommunicationChannel;
import com.crm.backend.modules.module10_communication_webhooks.entity.DeliveryStatus;
import com.crm.backend.modules.module10_communication_webhooks.entity.MessageDirection;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
public class CommunicationMessageResponse {

    private final Long id;
    private final CommunicationChannel channel;
    private final MessageDirection direction;
    private final DeliveryStatus status;
    private final String recipientAddress;
    private final String senderAddress;
    private final String subject;
    private final String body;
    private final Integer durationSeconds;
    private final String providerMessageId;
    private final String idempotencyKey;
    private final Boolean webhookSignatureValid;
    private final String errorMessage;
    private final Long contactId;
    private final String contactName;
    private final Long leadId;
    private final String leadName;
    private final Long dealId;
    private final String dealName;
    private final Long assignedToId;
    private final String assignedToName;
    private final Long sentById;
    private final String sentByName;
    private final Instant dispatchedAt;
    private final Instant deliveredAt;
    private final Instant readAt;
    private final Instant createdAt;
    private final Instant updatedAt;
}
