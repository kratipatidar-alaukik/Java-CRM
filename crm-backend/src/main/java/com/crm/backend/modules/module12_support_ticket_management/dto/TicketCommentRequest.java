package com.crm.backend.modules.module12_support_ticket_management.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TicketCommentRequest {

    @NotBlank(message = "Comment body is required")
    @Size(max = 2500, message = "Comment must not exceed 2500 characters")
    private String body;

    private Boolean isInternal = false;
}