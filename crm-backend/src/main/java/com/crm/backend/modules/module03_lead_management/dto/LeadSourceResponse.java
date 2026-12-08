package com.crm.backend.modules.module03_lead_management.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class LeadSourceResponse {

    private final Long id;
    private final String name;
    private final String description;
    private final Boolean isActive;
}