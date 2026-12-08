package com.crm.backend.modules.module03_lead_management.dto;

import com.crm.backend.modules.module03_lead_management.entity.LeadStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class LeadStatusUpdateRequest {

    @NotNull(message = "Lead status is required")
    private LeadStatus status;
}