package com.crm.backend.modules.module11_campaign_management.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ExternalRecipientRequest {

    @Size(max = 150, message = "Recipient name must not exceed 150 characters")
    private String recipientName;

    @Email(message = "Invalid recipient email")
    @Size(max = 180, message = "Recipient email must not exceed 180 characters")
    private String recipientEmail;

    @Size(max = 30, message = "Recipient phone must not exceed 30 characters")
    private String recipientPhone;

    private Long leadId;

    @Size(max = 500, message = "Notes must not exceed 500 characters")
    private String notes;
}