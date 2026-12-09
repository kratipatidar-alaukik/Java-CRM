package com.crm.backend.modules.module08_meeting_calendar.dto;

import com.crm.backend.modules.module08_meeting_calendar.entity.MeetingStatus;
import com.crm.backend.modules.module08_meeting_calendar.entity.MeetingType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.List;

@Getter
@Setter
public class UpdateMeetingRequest {

    @NotBlank(message = "Meeting title is required")
    @Size(max = 200, message = "Title must not exceed 200 characters")
    private String title;

    @Size(max = 2000, message = "Description must not exceed 2000 characters")
    private String description;

    @NotNull(message = "Meeting type is required")
    private MeetingType meetingType;

    @NotNull(message = "Meeting status is required")
    private MeetingStatus status;

    @NotNull(message = "Start time is required")
    private Instant startTime;

    @NotNull(message = "End time is required")
    private Instant endTime;

    @Size(max = 255, message = "Location must not exceed 255 characters")
    private String location;

    @Size(max = 500, message = "Meeting link must not exceed 500 characters")
    private String meetingLink;

    @Size(max = 2000, message = "Agenda must not exceed 2000 characters")
    private String agenda;

    @Size(max = 2000, message = "Outcome notes must not exceed 2000 characters")
    private String outcomeNotes;

    @Min(value = 0, message = "Reminder minutes must be 0 or greater")
    @Max(value = 10080, message = "Reminder minutes must not exceed 7 days (10080 minutes)")
    private Integer reminderMinutesBefore = 15;

    private Long organizerId;

    private Long contactId;

    private Long leadId;

    private Long dealId;

    @Valid
    private List<MeetingParticipantRequest> participants;
}