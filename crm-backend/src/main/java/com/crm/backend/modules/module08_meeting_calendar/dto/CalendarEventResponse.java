package com.crm.backend.modules.module08_meeting_calendar.dto;

import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
public class CalendarEventResponse {

    private final String eventKey;
    private final Long sourceId;
    private final String eventType;
    private final String title;
    private final String subtitle;
    private final String status;
    private final Instant startTime;
    private final Instant endTime;
    private final Long ownerId;
    private final String ownerName;
    private final Long contactId;
    private final String contactName;
    private final String locationOrLink;
}