package com.crm.backend.modules.module18_ai_integration.service;

import com.crm.backend.common.exception.CrmException;
import com.crm.backend.integration.ai.AiProvider;
import com.crm.backend.modules.module08_meeting_calendar.entity.Meeting;
import com.crm.backend.modules.module08_meeting_calendar.repository.MeetingRepository;
import com.crm.backend.modules.module12_support_ticket_management.entity.SupportTicket;
import com.crm.backend.modules.module12_support_ticket_management.entity.TicketComment;
import com.crm.backend.modules.module12_support_ticket_management.repository.SupportTicketRepository;
import com.crm.backend.modules.module16_reports_analytics.dto.LeadReportResponse;
import com.crm.backend.modules.module16_reports_analytics.dto.SalesReportResponse;
import com.crm.backend.modules.module16_reports_analytics.service.ReportService;
import com.crm.backend.modules.module18_ai_integration.dto.SummaryResponse;
import com.crm.backend.modules.module18_ai_integration.entity.AiFeatureType;
import com.crm.backend.modules.module18_ai_integration.guard.AiPermissionGuard;
import com.crm.backend.security.principal.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SummaryAssistantService {

    private final MeetingRepository meetingRepository;
    private final SupportTicketRepository supportTicketRepository;
    private final ReportService reportService;
    private final AiPermissionGuard permissionGuard;
    private final AiProvider aiProvider;
    private final AiInteractionRecorder interactionRecorder;

    @Transactional
    public SummaryResponse summarizeMeeting(Long meetingId, CustomUserDetails actor) {
        Meeting meeting = meetingRepository.findByIdWithDetails(meetingId)
                .orElseThrow(() -> CrmException.notFound("Meeting not found"));
        permissionGuard.assertCanAccessMeeting(actor, meeting);

        List<String> keyPoints = new ArrayList<>();
        keyPoints.add("Status: " + meeting.getStatus().name() + " · Type: " + meeting.getMeetingType().name());
        if (meeting.getContact() != null) {
            keyPoints.add("Customer contact: " + meeting.getContact().getFullName());
        }
        if (meeting.getAgenda() != null && !meeting.getAgenda().isBlank()) {
            keyPoints.add("Agenda: " + meeting.getAgenda());
        }
        if (meeting.getOutcomeNotes() != null && !meeting.getOutcomeNotes().isBlank()) {
            keyPoints.add("Recorded outcome: " + meeting.getOutcomeNotes());
        }

        List<String> actionItems = new ArrayList<>();
        if (meeting.getOutcomeNotes() != null && !meeting.getOutcomeNotes().isBlank()) {
            actionItems.add("Send post-meeting recap email capturing agreed next steps.");
        } else {
            actionItems.add("Record outcome notes once the meeting finishes.");
        }
        if (meeting.getDealId() != null) {
            actionItems.add("Review Deal #" + meeting.getDealId() + " stage and next milestone.");
        } else {
            actionItems.add("Create a follow-up task or link a Deal if opportunity qualified.");
        }

        String fallbackSummary = String.format(
                "Meeting '%s' (%s) organized by %s. %s",
                meeting.getTitle(),
                meeting.getStatus().name(),
                meeting.getOrganizer().getFullName(),
                meeting.getOutcomeNotes() != null && !meeting.getOutcomeNotes().isBlank()
                        ? "Outcome: " + meeting.getOutcomeNotes()
                        : "Agenda focus: " + (meeting.getAgenda() != null ? meeting.getAgenda() : "Customer sync")
        );

        String summary = aiProvider.generateText(
                "Summarize this CRM meeting in 2-3 clear sentences focusing on decisions and next steps.",
                String.join("\n", keyPoints)
        ).orElse(fallbackSummary);

        String mode = aiProvider.getProviderModeLabel();
        interactionRecorder.record(
                actor.getId(),
                AiFeatureType.MEETING_SUMMARY,
                "MEETING",
                meeting.getId(),
                "Summarize meeting #" + meeting.getId(),
                summary,
                mode
        );

        return SummaryResponse.builder()
                .entityType("MEETING")
                .entityId(meeting.getId())
                .title(meeting.getTitle())
                .summary(summary)
                .keyPoints(keyPoints)
                .actionItems(actionItems)
                .providerMode(mode)
                .build();
    }

    @Transactional
    public SummaryResponse suggestTicketReply(Long ticketId, CustomUserDetails actor) {
        SupportTicket ticket = supportTicketRepository.findByIdWithDetails(ticketId)
                .orElseThrow(() -> CrmException.notFound("Support ticket not found"));
        permissionGuard.assertCanAccessTicket(actor, ticket);

        String customerName = ticket.getContact() != null ? ticket.getContact().getFullName() : "Customer";
        String lastComment = ticket.getComments().isEmpty()
                ? "No replies logged yet."
                : ticket.getComments().get(ticket.getComments().size() - 1).getBody();

        List<String> keyPoints = List.of(
                "Ticket: " + ticket.getTicketNumber() + " · Priority: " + ticket.getPriority().name(),
                "Status: " + ticket.getStatus().name() + " · Category: " + ticket.getCategory().name(),
                "Latest update: " + lastComment
        );

        List<String> actionItems = List.of(
                "Verify root cause / reproduction steps before replying.",
                "Confirm SLA target and keep ticket status updated after customer response."
        );

        String fallbackDraftReply = String.format(
                "Hello %s,\n\nThank you for reaching out regarding %s (%s). "
                        + "Our support team is actively reviewing the issue (%s priority) and will share a resolution update shortly.\n\nBest regards,\n%s",
                customerName,
                ticket.getTicketNumber(),
                ticket.getSubject(),
                ticket.getPriority().name(),
                actor.getFullName()
        );

        String replyDraft = aiProvider.generateText(
                "Draft a polite, clear CRM support reply (review before sending) for this ticket context.",
                "Subject: " + ticket.getSubject() + "\nDescription: " + ticket.getDescription() + "\nLatest comment: " + lastComment
        ).orElse(fallbackDraftReply);

        String mode = aiProvider.getProviderModeLabel();
        interactionRecorder.record(
                actor.getId(),
                AiFeatureType.TICKET_REPLY,
                "TICKET",
                ticket.getId(),
                "Suggest reply for ticket " + ticket.getTicketNumber(),
                replyDraft,
                mode
        );

        return SummaryResponse.builder()
                .entityType("TICKET")
                .entityId(ticket.getId())
                .title(ticket.getTicketNumber() + " — " + ticket.getSubject())
                .summary(replyDraft)
                .keyPoints(keyPoints)
                .actionItems(actionItems)
                .providerMode(mode)
                .build();
    }

    @Transactional
    public SummaryResponse summarizeReport(CustomUserDetails actor) {
        Long scopeUser = permissionGuard.resolveAssigneeScope(actor);
        LeadReportResponse leads = reportService.getLeadReport(null, null, scopeUser, actor);
        SalesReportResponse sales = reportService.getSalesReport(null, null, scopeUser, actor);

        List<String> keyPoints = List.of(
                "Scope: " + permissionGuard.describeScope(actor),
                "Leads: " + leads.getTotalLeads() + " total · " + leads.getConvertedLeads() + " converted (" + leads.getConversionRatePercent() + "%)",
                "Pipeline: " + sales.getOpenDeals() + " open deals worth $" + sales.getOpenPipelineValue(),
                "Closed Sales: " + sales.getWonDeals() + " won worth $" + sales.getWonRevenue() + " (" + sales.getWinRatePercent() + "% win rate)"
        );

        List<String> actionItems = List.of(
                leads.getQualifiedLeads() > 0
                        ? "Prioritize converting " + leads.getQualifiedLeads() + " qualified lead(s) into active pipeline deals."
                        : "Focus on capturing and qualifying top-of-funnel leads.",
                sales.getOpenDeals() > 0
                        ? "Advance open pipeline deals ($" + sales.getOpenPipelineValue() + ") toward Proposal & Negotiation."
                        : "Build pipeline coverage by creating deals from qualified leads."
        );

        String fallbackSummary = String.format(
                "Across %s, lead conversion stands at %.1f%% (%d/%d leads converted) with $%s in open pipeline and $%s in won revenue (%.1f%% win rate).",
                permissionGuard.describeScope(actor),
                leads.getConversionRatePercent(),
                leads.getConvertedLeads(),
                leads.getTotalLeads(),
                sales.getOpenPipelineValue(),
                sales.getWonRevenue(),
                sales.getWinRatePercent()
        );

        String summary = aiProvider.generateText(
                "Summarize these CRM sales & lead metrics in an executive 2-3 sentence brief.",
                String.join("\n", keyPoints)
        ).orElse(fallbackSummary);

        String mode = aiProvider.getProviderModeLabel();
        interactionRecorder.record(
                actor.getId(),
                AiFeatureType.REPORT_SUMMARY,
                "REPORT",
                actor.getId(),
                "Executive CRM Report Summary",
                summary,
                mode
        );

        return SummaryResponse.builder()
                .entityType("REPORT")
                .entityId(actor.getId())
                .title("CRM Executive Summary — " + permissionGuard.describeScope(actor))
                .summary(summary)
                .keyPoints(keyPoints)
                .actionItems(actionItems)
                .providerMode(mode)
                .build();
    }
}
