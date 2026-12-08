package com.crm.backend.modules.module03_lead_management.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class LeadAssignRequest {

    @NotNull(message = "Assignee user ID is required")
    private Long assignedToId;

    @Size(max = 255, message = "Reason must not exceed 255 characters")
    private String reason;
}