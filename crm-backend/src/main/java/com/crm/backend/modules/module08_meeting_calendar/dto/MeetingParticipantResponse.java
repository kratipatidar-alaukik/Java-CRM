package com.crm.backend.modules.module08_meeting_calendar.dto;

import com.crm.backend.modules.module08_meeting_calendar.entity.ParticipantStatus;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class MeetingParticipantResponse {

    private final Long id;
    private final Long userId;
    private final String userName;
    private final String userEmail;
    private final Long contactId;
    private final String contactName;
    private final String externalEmail;
    private final String externalName;
    private final ParticipantStatus rsvpStatus;
    private final Boolean isRequired;
}