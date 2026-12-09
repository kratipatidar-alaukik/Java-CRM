package com.crm.backend.modules.module12_support_ticket_management.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class TicketSummaryResponse {

    private final long totalTickets;
    private final long openTickets;
    private final long inProgressTickets;
    private final long resolvedTickets;
    private final long slaBreachedTickets;
}