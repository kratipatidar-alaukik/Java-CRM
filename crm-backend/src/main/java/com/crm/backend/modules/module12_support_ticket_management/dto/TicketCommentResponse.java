package com.crm.backend.modules.module12_support_ticket_management.dto;

import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
public class TicketCommentResponse {

    private final Long id;
    private final Long ticketId;
    private final Long authorId;
    private final String authorName;
    private final String body;
    private final Boolean isInternal;
    private final Instant createdAt;
    private final Instant updatedAt;
}