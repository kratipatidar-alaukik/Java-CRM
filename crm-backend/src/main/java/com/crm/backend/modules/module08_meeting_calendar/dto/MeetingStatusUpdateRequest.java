package com.crm.backend.modules.module08_meeting_calendar.dto;

import com.crm.backend.modules.module08_meeting_calendar.entity.MeetingStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class MeetingStatusUpdateRequest {

    @NotNull(message = "Meeting status is required")
    private MeetingStatus status;

    @Size(max = 2000, message = "Outcome notes must not exceed 2000 characters")
    private String outcomeNotes;
}