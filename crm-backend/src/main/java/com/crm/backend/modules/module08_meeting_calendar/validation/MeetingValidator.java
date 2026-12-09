package com.crm.backend.modules.module08_meeting_calendar.validation;

import com.crm.backend.common.exception.CrmException;
import com.crm.backend.modules.module08_meeting_calendar.dto.MeetingParticipantRequest;
import com.crm.backend.modules.module08_meeting_calendar.entity.MeetingStatus;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;

@Component
public class MeetingValidator {

    public void validateTimeRange(Instant startTime, Instant endTime) {
        if (startTime == null || endTime == null) {
            throw CrmException.badRequest("Meeting start time and end time are required");
        }
        if (!endTime.isAfter(startTime)) {
            throw CrmException.badRequest("Meeting end time must be after start time");
        }
    }

    public void validateParticipants(List<MeetingParticipantRequest> participants) {
        if (participants == null || participants.isEmpty()) {
            return;
        }
        for (MeetingParticipantRequest req : participants) {
            boolean hasUser = req.getUserId() != null;
            boolean hasContact = req.getContactId() != null;
            boolean hasEmail = req.getExternalEmail() != null && !req.getExternalEmail().isBlank();

            if (!hasUser && !hasContact && !hasEmail) {
                throw CrmException.badRequest("Each participant must specify a userId, contactId, or externalEmail");
            }
            if (hasUser && hasContact) {
                throw CrmException.badRequest("A participant cannot reference both a CRM user and a contact simultaneously");
            }
        }
    }

    public void validateStatusTransition(MeetingStatus current, MeetingStatus target) {
        if (current == target || target == null) {
            return;
        }
        if (current == MeetingStatus.CANCELLED && target == MeetingStatus.COMPLETED) {
            throw CrmException.badRequest("A cancelled meeting cannot be marked completed directly; reschedule it first");
        }
    }
}