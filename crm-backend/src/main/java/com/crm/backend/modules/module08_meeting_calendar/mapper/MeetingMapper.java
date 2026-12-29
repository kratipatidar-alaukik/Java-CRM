package com.crm.backend.modules.module08_meeting_calendar.mapper;

import com.crm.backend.modules.module08_meeting_calendar.dto.CalendarEventResponse;
import com.crm.backend.modules.module08_meeting_calendar.dto.MeetingParticipantResponse;
import com.crm.backend.modules.module08_meeting_calendar.dto.MeetingResponse;
import com.crm.backend.modules.module08_meeting_calendar.entity.Meeting;
import com.crm.backend.modules.module08_meeting_calendar.entity.MeetingParticipant;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class MeetingMapper {

    public MeetingResponse toResponse(Meeting meeting) {
        List<MeetingParticipantResponse> participantResponses = meeting.getParticipants() == null
                ? List.of()
                : meeting.getParticipants().stream()
                .map(this::toParticipantResponse)
                .toList();

        return MeetingResponse.builder()
                .id(meeting.getId())
                .title(meeting.getTitle())
                .description(meeting.getDescription())
                .meetingType(meeting.getMeetingType())
                .status(meeting.getStatus())
                .startTime(meeting.getStartTime())
                .endTime(meeting.getEndTime())
                .location(meeting.getLocation())
                .meetingLink(meeting.getMeetingLink())
                .agenda(meeting.getAgenda())
                .outcomeNotes(meeting.getOutcomeNotes())
                .reminderMinutesBefore(meeting.getReminderMinutesBefore())
                .reminderSent(meeting.getReminderSent())
                .organizerId(meeting.getOrganizer() != null ? meeting.getOrganizer().getId() : null)
                .organizerName(meeting.getOrganizer() != null ? meeting.getOrganizer().getFullName() : null)
                .contactId(meeting.getContact() != null ? meeting.getContact().getId() : null)
                .contactName(meeting.getContact() != null ? meeting.getContact().getFullName() : null)
                .leadId(meeting.getLeadId())
                .dealId(meeting.getDealId())
                .participants(participantResponses)
                .createdAt(meeting.getCreatedAt())
                .updatedAt(meeting.getUpdatedAt())
                .build();
    }

    public MeetingParticipantResponse toParticipantResponse(MeetingParticipant participant) {
        return MeetingParticipantResponse.builder()
                .id(participant.getId())
                .userId(participant.getUser() != null ? participant.getUser().getId() : null)
                .userName(participant.getUser() != null ? participant.getUser().getFullName() : null)
                .userEmail(participant.getUser() != null ? participant.getUser().getEmail() : null)
                .contactId(participant.getContact() != null ? participant.getContact().getId() : null)
                .contactName(participant.getContact() != null ? participant.getContact().getFullName() : null)
                .externalEmail(participant.getExternalEmail())
                .externalName(participant.getExternalName())
                .rsvpStatus(participant.getRsvpStatus())
                .isRequired(participant.getIsRequired())
                .build();
    }

    public CalendarEventResponse toCalendarEvent(Meeting meeting) {
        String locationOrLink = meeting.getMeetingLink() != null && !meeting.getMeetingLink().isBlank()
                ? meeting.getMeetingLink()
                : meeting.getLocation();

        return CalendarEventResponse.builder()
                .eventKey("MEETING-" + meeting.getId())
                .sourceId(meeting.getId())
                .eventType("MEETING")
                .title(meeting.getTitle())
                .subtitle(meeting.getMeetingType() != null ? meeting.getMeetingType().name() : null)
                .status(meeting.getStatus() != null ? meeting.getStatus().name() : null)
                .startTime(meeting.getStartTime())
                .endTime(meeting.getEndTime())
                .ownerId(meeting.getOrganizer() != null ? meeting.getOrganizer().getId() : null)
                .ownerName(meeting.getOrganizer() != null ? meeting.getOrganizer().getFullName() : null)
                .contactId(meeting.getContact() != null ? meeting.getContact().getId() : null)
                .contactName(meeting.getContact() != null ? meeting.getContact().getFullName() : null)
                .locationOrLink(locationOrLink)
                .build();
    }
}