package com.crm.backend.modules.module12_support_ticket_management.dto;

import com.crm.backend.modules.module12_support_ticket_management.entity.TicketCategory;
import com.crm.backend.modules.module12_support_ticket_management.entity.TicketPriority;
import com.crm.backend.modules.module12_support_ticket_management.entity.TicketSource;
import com.crm.backend.modules.module12_support_ticket_management.entity.TicketStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
public class UpdateTicketRequest {

    @NotBlank(message = "Ticket subject is required")
    @Size(max = 220, message = "Subject must not exceed 220 characters")
    private String subject;

    @Size(max = 4000, message = "Description must not exceed 4000 characters")
    private String description;

    @NotNull(message = "Category is required")
    private TicketCategory category;

    @NotNull(message = "Priority is required")
    private TicketPriority priority;

    @NotNull(message = "Status is required")
    private TicketStatus status;

    @NotNull(message = "Source is required")
    private TicketSource source;

    private Instant slaDueAt;

    @Size(max = 2000, message = "Resolution notes must not exceed 2000 characters")
    private String resolutionNotes;

    private Long contactId;

    private Long companyId;

    private Long dealId;

    private Long assignedToId;
}