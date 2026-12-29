package com.crm.backend.integration.email;

import java.time.Instant;
import java.util.List;

/**
 * After-commit event carrying a detached snapshot of meeting details and invited recipient emails.
 */
public record MeetingInvitationEvent(
        Long meetingId,
        String actionLabel,
        String title,
        String meetingType,
        String status,
        Instant startTime,
        Instant endTime,
        String location,
        String meetingLink,
        String agenda,
        String description,
        String organizerName,
        String organizerEmail,
        List<InviteRecipient> recipients
) {
    public record InviteRecipient(String email, String name) {}
}
