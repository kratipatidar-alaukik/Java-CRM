package com.crm.backend.modules.module12_support_ticket_management.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TicketAssignRequest {

    @NotNull(message = "Assignee user ID is required")
    private Long assignedToId;
}