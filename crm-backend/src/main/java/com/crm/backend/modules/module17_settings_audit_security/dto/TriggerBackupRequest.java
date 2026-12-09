package com.crm.backend.modules.module17_settings_audit_security.dto;

import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TriggerBackupRequest {

    @Size(max = 500, message = "Notes must not exceed 500 characters")
    private String notes;
}