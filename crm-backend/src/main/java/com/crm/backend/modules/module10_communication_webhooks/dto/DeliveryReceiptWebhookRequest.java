package com.crm.backend.modules.module10_communication_webhooks.dto;

import com.crm.backend.modules.module10_communication_webhooks.entity.DeliveryStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class DeliveryReceiptWebhookRequest {

    @NotBlank(message = "External event ID is required")
    @Size(max = 140)
    private String externalEventId;

    @NotBlank(message = "Provider message ID is required")
    @Size(max = 140)
    private String providerMessageId;

    @NotNull(message = "Delivery status is required")
    private DeliveryStatus status;

    @Size(max = 500)
    private String errorMessage;
}
