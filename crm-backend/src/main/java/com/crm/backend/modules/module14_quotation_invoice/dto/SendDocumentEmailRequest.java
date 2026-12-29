package com.crm.backend.modules.module14_quotation_invoice.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class SendDocumentEmailRequest {

    @NotBlank(message = "Recipient email is required")
    @Email(message = "Please enter a valid recipient email address")
    private String recipientEmail;

    private String subject;

    private String message;
}
