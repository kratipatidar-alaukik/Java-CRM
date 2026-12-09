package com.crm.backend.modules.module08_meeting_calendar.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class MeetingParticipantRequest {

    private Long userId;

    private Long contactId;

    @Email(message = "Invalid external participant email")
    @Size(max = 180, message = "External email must not exceed 180 characters")
    private String externalEmail;

    @Size(max = 150, message = "External name must not exceed 150 characters")
    private String externalName;

    private Boolean isRequired = true;
}