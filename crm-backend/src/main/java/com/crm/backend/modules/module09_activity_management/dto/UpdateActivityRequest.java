package com.crm.backend.modules.module09_activity_management.dto;

import com.crm.backend.modules.module09_activity_management.entity.ActivityDirection;
import com.crm.backend.modules.module09_activity_management.entity.ActivityType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
public class UpdateActivityRequest {

    @NotNull(message = "Activity type is required")
    private ActivityType activityType;

    private ActivityDirection direction;

    @NotBlank(message = "Subject is required")
    @Size(max = 250, message = "Subject must not exceed 250 characters")
    private String subject;

    @Size(max = 3000, message = "Description must not exceed 3000 characters")
    private String description;

    @Size(max = 120, message = "Outcome must not exceed 120 characters")
    private String outcome;

    @Min(value = 0, message = "Duration cannot be negative")
    @Max(value = 1440, message = "Duration cannot exceed 1440 minutes (24 hours)")
    private Integer durationMinutes;

    @NotNull(message = "Occurred timestamp is required")
    private Instant occurredAt;

    private Boolean isPinned;

    private Long contactId;

    private Long companyId;

    private Long leadId;

    private Long dealId;

    private Long taskId;

    private Long meetingId;
}