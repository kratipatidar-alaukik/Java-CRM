package com.crm.backend.modules.module08_meeting_calendar.dto;

import com.crm.backend.modules.module08_meeting_calendar.entity.ParticipantStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ParticipantRsvpRequest {

    @NotNull(message = "RSVP status is required")
    private ParticipantStatus rsvpStatus;
}