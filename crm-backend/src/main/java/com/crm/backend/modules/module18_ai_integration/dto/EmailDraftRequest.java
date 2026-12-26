package com.crm.backend.modules.module18_ai_integration.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class EmailDraftRequest {

    private Long contactId;
    private Long leadId;

    @NotBlank(message = "Tone is required")
    @Size(max = 40)
    private String tone = "PROFESSIONAL";

    @NotBlank(message = "Intent is required")
    @Size(max = 500, message = "Intent cannot exceed 500 characters")
    private String intent;
}
