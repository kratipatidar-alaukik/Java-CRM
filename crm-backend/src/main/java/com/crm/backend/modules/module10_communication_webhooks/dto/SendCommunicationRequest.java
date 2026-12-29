package com.crm.backend.modules.module10_communication_webhooks.dto;

import com.crm.backend.modules.module10_communication_webhooks.entity.CommunicationChannel;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SendCommunicationRequest {

    @NotNull(message = "Channel is required")
    private CommunicationChannel channel;

    @NotBlank(message = "Recipient address is required")
    @Size(max = 180, message = "Recipient address must not exceed 180 characters")
    private String recipientAddress;

    @Size(max = 255, message = "Subject must not exceed 255 characters")
    private String subject;

    @NotBlank(message = "Message body is required")
    @Size(max = 8000, message = "Message body must not exceed 8000 characters")
    private String body;

    @Min(value = 0, message = "Call duration cannot be negative")
    private Integer durationSeconds;

    @Size(max = 80, message = "Template name must not exceed 80 characters")
    private String templateName;

    @Size(max = 20, message = "Template language must not exceed 20 characters")
    private String templateLanguage;

    private Long contactId;
    private Long leadId;
    private Long dealId;
}
