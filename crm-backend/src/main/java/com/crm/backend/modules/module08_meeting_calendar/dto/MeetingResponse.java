package com.crm.backend.modules.module08_meeting_calendar.dto;

import com.crm.backend.modules.module08_meeting_calendar.entity.MeetingStatus;
import com.crm.backend.modules.module08_meeting_calendar.entity.MeetingType;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.List;

@Getter
@Builder
public class MeetingResponse {

    private final Long id;
    private final String title;
    private final String description;
    private final MeetingType meetingType;
    private final MeetingStatus status;
    private final Instant startTime;
    private final Instant endTime;
    private final String location;
    private final String meetingLink;
    private final String agenda;
    private final String outcomeNotes;
    private final Integer reminderMinutesBefore;
    private final Boolean reminderSent;
    private final Long organizerId;
    private final String organizerName;
    private final Long contactId;
    private final String contactName;
    private final Long leadId;
    private final Long dealId;
    private final List<MeetingParticipantResponse> participants;
    private final Instant createdAt;
    private final Instant updatedAt;
}