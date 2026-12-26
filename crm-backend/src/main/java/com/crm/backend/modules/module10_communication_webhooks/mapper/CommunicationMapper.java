package com.crm.backend.modules.module10_communication_webhooks.mapper;

import com.crm.backend.modules.module10_communication_webhooks.dto.CommunicationMessageResponse;
import com.crm.backend.modules.module10_communication_webhooks.dto.WebhookLogResponse;
import com.crm.backend.modules.module10_communication_webhooks.entity.CommunicationMessage;
import com.crm.backend.modules.module10_communication_webhooks.entity.CommunicationWebhookLog;
import org.springframework.stereotype.Component;

@Component
public class CommunicationMapper {

    public CommunicationMessageResponse toResponse(CommunicationMessage msg) {
        return CommunicationMessageResponse.builder()
                .id(msg.getId())
                .channel(msg.getChannel())
                .direction(msg.getDirection())
                .status(msg.getStatus())
                .recipientAddress(msg.getRecipientAddress())
                .senderAddress(msg.getSenderAddress())
                .subject(msg.getSubject())
                .body(msg.getBody())
                .durationSeconds(msg.getDurationSeconds())
                .providerMessageId(msg.getProviderMessageId())
                .idempotencyKey(msg.getIdempotencyKey())
                .webhookSignatureValid(msg.getWebhookSignatureValid())
                .errorMessage(msg.getErrorMessage())
                .contactId(msg.getContact() != null ? msg.getContact().getId() : null)
                .contactName(msg.getContact() != null ? msg.getContact().getFullName() : null)
                .leadId(msg.getLead() != null ? msg.getLead().getId() : null)
                .leadName(msg.getLead() != null
                        ? (msg.getLead().getFirstName() + " " + msg.getLead().getLastName()).trim()
                        : null)
                .dealId(msg.getDeal() != null ? msg.getDeal().getId() : null)
                .dealName(msg.getDeal() != null ? msg.getDeal().getName() : null)
                .assignedToId(msg.getAssignedTo() != null ? msg.getAssignedTo().getId() : null)
                .assignedToName(msg.getAssignedTo() != null ? msg.getAssignedTo().getFullName() : null)
                .sentById(msg.getSentBy() != null ? msg.getSentBy().getId() : null)
                .sentByName(msg.getSentBy() != null ? msg.getSentBy().getFullName() : null)
                .dispatchedAt(msg.getDispatchedAt())
                .deliveredAt(msg.getDeliveredAt())
                .readAt(msg.getReadAt())
                .createdAt(msg.getCreatedAt())
                .updatedAt(msg.getUpdatedAt())
                .build();
    }

    public WebhookLogResponse toWebhookLogResponse(CommunicationWebhookLog log) {
        return WebhookLogResponse.builder()
                .id(log.getId())
                .provider(log.getProvider())
                .eventType(log.getEventType())
                .externalEventId(log.getExternalEventId())
                .signatureValid(log.getSignatureValid())
                .processingStatus(log.getProcessingStatus())
                .errorDetail(log.getErrorDetail())
                .createdAt(log.getCreatedAt())
                .build();
    }
}
