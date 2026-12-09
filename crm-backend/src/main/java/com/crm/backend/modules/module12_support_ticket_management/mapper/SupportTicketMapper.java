package com.crm.backend.modules.module12_support_ticket_management.mapper;

import com.crm.backend.modules.module12_support_ticket_management.dto.TicketCommentResponse;
import com.crm.backend.modules.module12_support_ticket_management.dto.TicketResponse;
import com.crm.backend.modules.module12_support_ticket_management.entity.SupportTicket;
import com.crm.backend.modules.module12_support_ticket_management.entity.TicketComment;
import com.crm.backend.modules.module12_support_ticket_management.entity.TicketStatus;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;

@Component
public class SupportTicketMapper {

    public TicketResponse toResponse(SupportTicket ticket) {
        List<TicketCommentResponse> comments = ticket.getComments() == null
                ? List.of()
                : ticket.getComments().stream()
                .map(this::toCommentResponse)
                .toList();

        boolean breached = ticket.getSlaDueAt() != null
                && Instant.now().isAfter(ticket.getSlaDueAt())
                && ticket.getStatus() != TicketStatus.RESOLVED
                && ticket.getStatus() != TicketStatus.CLOSED;

        return TicketResponse.builder()
                .id(ticket.getId())
                .ticketNumber(ticket.getTicketNumber())
                .subject(ticket.getSubject())
                .description(ticket.getDescription())
                .category(ticket.getCategory())
                .priority(ticket.getPriority())
                .status(ticket.getStatus())
                .source(ticket.getSource())
                .slaDueAt(ticket.getSlaDueAt())
                .slaBreached(breached)
                .firstRespondedAt(ticket.getFirstRespondedAt())
                .resolvedAt(ticket.getResolvedAt())
                .closedAt(ticket.getClosedAt())
                .resolutionNotes(ticket.getResolutionNotes())
                .contactId(ticket.getContact() != null ? ticket.getContact().getId() : null)
                .contactName(ticket.getContact() != null ? ticket.getContact().getFullName() : null)
                .companyId(ticket.getCompanyId())
                .dealId(ticket.getDealId())
                .assignedToId(ticket.getAssignedTo() != null ? ticket.getAssignedTo().getId() : null)
                .assignedToName(ticket.getAssignedTo() != null ? ticket.getAssignedTo().getFullName() : null)
                .createdById(ticket.getCreatedBy() != null ? ticket.getCreatedBy().getId() : null)
                .createdByName(ticket.getCreatedBy() != null ? ticket.getCreatedBy().getFullName() : null)
                .comments(comments)
                .createdAt(ticket.getCreatedAt())
                .updatedAt(ticket.getUpdatedAt())
                .build();
    }

    public TicketCommentResponse toCommentResponse(TicketComment comment) {
        return TicketCommentResponse.builder()
                .id(comment.getId())
                .ticketId(comment.getTicket() != null ? comment.getTicket().getId() : null)
                .authorId(comment.getAuthor() != null ? comment.getAuthor().getId() : null)
                .authorName(comment.getAuthor() != null ? comment.getAuthor().getFullName() : null)
                .body(comment.getBody())
                .isInternal(comment.getIsInternal())
                .createdAt(comment.getCreatedAt())
                .updatedAt(comment.getUpdatedAt())
                .build();
    }
}