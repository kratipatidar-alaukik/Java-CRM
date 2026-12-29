package com.crm.backend.modules.module07_task_followup.dto.followup;

import com.crm.backend.modules.module07_task_followup.entity.FollowUpType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
public class FollowUpRequest {

    @NotNull(message = "Follow-up type is required")
    private FollowUpType type;

    @Size(max = 1500, message = "Notes must not exceed 1500 characters")
    private String notes;

    @NotNull(message = "Scheduled date/time is required")
    private Instant scheduledAt;

    private Long leadId;

    private Long contactId;

    private Long dealId;

    private Long assignedToId;
}