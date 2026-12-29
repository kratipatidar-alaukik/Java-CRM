package com.crm.backend.modules.module12_support_ticket_management.dto;

import com.crm.backend.modules.module12_support_ticket_management.entity.TicketCategory;
import com.crm.backend.modules.module12_support_ticket_management.entity.TicketPriority;
import com.crm.backend.modules.module12_support_ticket_management.entity.TicketSource;
import com.crm.backend.modules.module12_support_ticket_management.entity.TicketStatus;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.List;

@Getter
@Builder
public class TicketResponse {

    private final Long id;
    private final String ticketNumber;
    private final String subject;
    private final String description;
    private final TicketCategory category;
    private final TicketPriority priority;
    private final TicketStatus status;
    private final TicketSource source;
    private final Instant slaDueAt;
    private final boolean slaBreached;
    private final Instant firstRespondedAt;
    private final Instant resolvedAt;
    private final Instant closedAt;
    private final String resolutionNotes;
    private final Long contactId;
    private final String contactName;
    private final Long companyId;
    private final Long dealId;
    private final Long assignedToId;
    private final String assignedToName;
    private final Long createdById;
    private final String createdByName;
    private final List<TicketCommentResponse> comments;
    private final Instant createdAt;
    private final Instant updatedAt;
}