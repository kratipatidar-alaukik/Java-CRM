package com.crm.backend.modules.module10_communication_webhooks.dto;

import com.crm.backend.modules.module10_communication_webhooks.entity.CommunicationChannel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class InboundWebhookPayload {

    @NotBlank(message = "External event ID is required for idempotency")
    @Size(max = 140)
    private String externalEventId;

    @Size(max = 140)
    private String providerMessageId;

    @NotNull(message = "Channel is required")
    private CommunicationChannel channel;

    @NotBlank(message = "Sender address is required")
    @Size(max = 180)
    private String senderAddress;

    @Size(max = 180)
    private String recipientAddress;

    @Size(max = 255)
    private String subject;

    @NotBlank(message = "Message body is required")
    private String body;

    private Long contactId;
    private Long assignedToId;
}
