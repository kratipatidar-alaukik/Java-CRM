package com.crm.backend.modules.module03_lead_management.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class LeadSourceRequest {

    @NotBlank(message = "Lead source name is required")
    @Size(max = 80, message = "Lead source name must not exceed 80 characters")
    private String name;

    @Size(max = 255, message = "Description must not exceed 255 characters")
    private String description;

    private Boolean isActive = true;
}