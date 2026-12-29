package com.crm.backend.modules.module06_deal_pipeline.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class DealAssignRequest {

    @NotNull(message = "Assignee user ID is required")
    private Long assignedToId;
}