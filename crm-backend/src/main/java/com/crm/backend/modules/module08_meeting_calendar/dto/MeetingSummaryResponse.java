package com.crm.backend.modules.module08_meeting_calendar.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class MeetingSummaryResponse {

    private final long totalMeetings;
    private final long todayMeetings;
    private final long scheduledMeetings;
    private final long completedMeetings;
    private final long cancelledMeetings;
}