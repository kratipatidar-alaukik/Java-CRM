package com.crm.backend.modules.module18_ai_integration.service;

import com.crm.backend.integration.ai.AiProvider;
import com.crm.backend.modules.module01_auth_user_management.entity.RoleName;
import com.crm.backend.modules.module04_contact_management.repository.ContactRepository;
import com.crm.backend.modules.module05_company_management.repository.CompanyRepository;
import com.crm.backend.modules.module07_task_followup.entity.TaskStatus;
import com.crm.backend.modules.module07_task_followup.repository.TaskRepository;
import com.crm.backend.modules.module08_meeting_calendar.entity.MeetingStatus;
import com.crm.backend.modules.module08_meeting_calendar.repository.MeetingRepository;
import com.crm.backend.modules.module11_campaign_management.entity.CampaignStatus;
import com.crm.backend.modules.module11_campaign_management.repository.CampaignRepository;
import com.crm.backend.modules.module12_support_ticket_management.entity.TicketStatus;
import com.crm.backend.modules.module12_support_ticket_management.repository.SupportTicketRepository;
import com.crm.backend.modules.module13_product_service_management.repository.ProductRepository;
import com.crm.backend.modules.module16_reports_analytics.dto.BillingReportResponse;
import com.crm.backend.modules.module16_reports_analytics.dto.EmployeeReportResponse;
import com.crm.backend.modules.module16_reports_analytics.dto.LeadReportResponse;
import com.crm.backend.modules.module16_reports_analytics.dto.ReportBreakdownItem;
import com.crm.backend.modules.module16_reports_analytics.dto.SalesReportResponse;
import com.crm.backend.modules.module16_reports_analytics.service.ReportService;
import com.crm.backend.modules.module18_ai_integration.dto.AiChatRequest;
import com.crm.backend.modules.module18_ai_integration.dto.AiChatResponse;
import com.crm.backend.modules.module18_ai_integration.entity.AiFeatureType;
import com.crm.backend.modules.module18_ai_integration.guard.AiPermissionGuard;
import com.crm.backend.security.principal.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ChatbotService {

    private final ReportService reportService;
    private final TaskRepository taskRepository;
    private final SupportTicketRepository ticketRepository;
    private final MeetingRepository meetingRepository;
    private final ContactRepository contactRepository;
    private final CompanyRepository companyRepository;
    private final CampaignRepository campaignRepository;
    private final ProductRepository productRepository;
    private final AiPermissionGuard permissionGuard;
    private final AiProvider aiProvider;
    private final AiInteractionRecorder interactionRecorder;

    @Transactional
    public AiChatResponse chat(AiChatRequest request, CustomUserDetails actor) {
        Long employeeScope = actor.getRoleName() == RoleName.EMPLOYEE ? actor.getId() : null;
        Long teamLeadScope = actor.getRoleName() == RoleName.TEAM_LEAD ? actor.getId() : null;
        String scopeLabel = permissionGuard.describeScope(actor);
        boolean isAdmin = actor.getRoleName() == RoleName.SUPER_ADMIN || actor.getRoleName() == RoleName.ADMIN;
        boolean isManager = actor.getRoleName() != RoleName.EMPLOYEE;

        LeadReportResponse leads = reportService.getLeadReport(null, null, employeeScope, actor);
        SalesReportResponse sales = reportService.getSalesReport(null, null, employeeScope, actor);
        BillingReportResponse billing = isAdmin ? reportService.getBillingReport(null, null) : null;
        List<EmployeeReportResponse> teamPerf = isManager ? reportService.getEmployeeReport(null, null) : List.of();

        long overdueTasks = taskRepository.searchTasks(
                null, null, null, null, null, null, Instant.now(), employeeScope, teamLeadScope, PageRequest.of(0, 1)
        ).getTotalElements();
        long pendingTasks = taskRepository.searchTasks(
                null, TaskStatus.PENDING, null, null, null, null, null, employeeScope, teamLeadScope, PageRequest.of(0, 1)
        ).getTotalElements();
        long completedTasks = taskRepository.searchTasks(
                null, TaskStatus.COMPLETED, null, null, null, null, null, employeeScope, teamLeadScope, PageRequest.of(0, 1)
        ).getTotalElements();

        long slaBreachedTickets = ticketRepository.searchTickets(
                null, null, null, null, null, Instant.now(), employeeScope, teamLeadScope, PageRequest.of(0, 1)
        ).getTotalElements();
        long openTickets = ticketRepository.searchTickets(
                null, TicketStatus.OPEN, null, null, null, null, employeeScope, teamLeadScope, PageRequest.of(0, 1)
        ).getTotalElements();
        long resolvedTickets = ticketRepository.searchTickets(
                null, TicketStatus.RESOLVED, null, null, null, null, employeeScope, teamLeadScope, PageRequest.of(0, 1)
        ).getTotalElements();

        long scheduledMeetings = meetingRepository.searchMeetings(
                null, MeetingStatus.SCHEDULED, null, null, null, null, Instant.now(), null, employeeScope, teamLeadScope, PageRequest.of(0, 1)
        ).getTotalElements();
        long completedMeetings = meetingRepository.searchMeetings(
                null, MeetingStatus.COMPLETED, null, null, null, null, null, null, employeeScope, teamLeadScope, PageRequest.of(0, 1)
        ).getTotalElements();

        long activeContacts = contactRepository.searchContacts(
                null, null, false, employeeScope, teamLeadScope, PageRequest.of(0, 1)
        ).getTotalElements();
        long activeCompanies = companyRepository.searchCompanies(
                null, null, null, true, employeeScope, PageRequest.of(0, 1)
        ).getTotalElements();
        long totalCampaigns = campaignRepository.searchCampaigns(
                null, null, null, employeeScope, teamLeadScope, PageRequest.of(0, 1)
        ).getTotalElements();
        long activeCampaigns = campaignRepository.searchCampaigns(
                null, CampaignStatus.ACTIVE, null, employeeScope, teamLeadScope, PageRequest.of(0, 1)
        ).getTotalElements();
        long activeProducts = productRepository.searchProducts(
                null, null, true, PageRequest.of(0, 1)
        ).getTotalElements();

        CrmMetricsSnapshot snapshot = new CrmMetricsSnapshot(
                leads, sales, billing, teamPerf,
                overdueTasks, pendingTasks, completedTasks,
                slaBreachedTickets, openTickets, resolvedTickets,
                scheduledMeetings, completedMeetings,
                activeContacts, activeCompanies, totalCampaigns, activeCampaigns, activeProducts
        );

        String crmPromptSnapshot = String.format(
                "User=%s (%s) | Scope=%s | Leads=%d (New=%d, Qualified=%d, Converted=%d, Conversion=%.1f%%) | "
                        + "Deals=%d (Open=%d, Won=%d, WinRate=%.1f%%, OpenPipeline=$%s, WonRevenue=$%s) | "
                        + "Contacts=%d | Companies=%d | Campaigns=%d/%d | Products=%d | "
                        + "Tasks(Pending=%d, Overdue=%d, Done=%d) | Meetings(Upcoming=%d, Done=%d) | Tickets(Open=%d, SLA=%d)",
                actor.getFullName(), actor.getRoleName().name(), scopeLabel,
                leads.getTotalLeads(), leads.getNewLeads(), leads.getQualifiedLeads(), leads.getConvertedLeads(), leads.getConversionRatePercent(),
                sales.getTotalDeals(), sales.getOpenDeals(), sales.getWonDeals(), sales.getWinRatePercent(), sales.getOpenPipelineValue(), sales.getWonRevenue(),
                activeContacts, activeCompanies, activeCampaigns, totalCampaigns, activeProducts,
                pendingTasks, overdueTasks, completedTasks,
                scheduledMeetings, completedMeetings,
                openTickets, slaBreachedTickets
        );

        String systemPrompt = "You are the CRM Assistant. Answer strictly using ONLY the RBAC-scoped CRM metrics provided below. "
                + "Never claim access to records outside the user's scope. Keep the answer concise, structured, and actionable.\n"
                + crmPromptSnapshot;

        String userPrompt = request.getContext() != null && !request.getContext().isBlank()
                ? request.getMessage().trim() + "\nContext: " + request.getContext().trim()
                : request.getMessage().trim();

        String fallbackAnswer = buildFallbackAnswer(request.getMessage(), scopeLabel, snapshot);
        String answer = aiProvider.generateText(systemPrompt, userPrompt).orElse(fallbackAnswer);
        String mode = aiProvider.getProviderModeLabel();

        interactionRecorder.record(
                actor.getId(),
                AiFeatureType.CHATBOT,
                "CRM_SCOPE",
                actor.getId(),
                request.getMessage().trim(),
                answer,
                mode
        );

        List<String> nextSuggestions = buildFollowUpSuggestions(
                request.getMessage(),
                request.getExcludeQuestions(),
                isManager,
                isAdmin
        );

        return AiChatResponse.builder()
                .answer(answer)
                .scopeApplied(scopeLabel)
                .providerMode(mode)
                .suggestions(nextSuggestions)
                .build();
    }

    private List<String> buildFollowUpSuggestions(
            String currentMessage,
            List<String> excludeQuestions,
            boolean isManager,
            boolean isAdmin
    ) {
        String currentNormalized = normalize(currentMessage);
        Set<String> excluded = new LinkedHashSet<>();
        excluded.add(currentNormalized);
        if (excludeQuestions != null) {
            for (String item : excludeQuestions) {
                String norm = normalize(item);
                if (!norm.isEmpty()) {
                    excluded.add(norm);
                }
            }
        }

        List<String> pool = new ArrayList<>(List.of(
                "Show my deals breakdown by pipeline stage",
                "Which lead source brings the most leads?",
                "What is our average won deal size and closed count?",
                "Which pipeline stage holds the highest deal value?",
                "How many deals are in Proposal or Negotiation?",
                "How many qualified leads are ready to convert?",
                "How many untouched NEW leads are awaiting first contact?",
                "What is the distribution of leads across statuses?",
                "How many lost leads and lost deals do we have?",
                "Compare lead conversion rate with deal win rate",
                "How many overdue tasks need immediate follow-up?",
                "How many pending vs completed tasks do we have?",
                "How many upcoming meetings are scheduled?",
                "How many completed meetings are recorded?",
                "Are there any SLA-breached support tickets?",
                "How many open vs resolved support tickets exist?",
                "How many active contacts are in my CRM scope?",
                "How many active customer companies are tracked?",
                "How many marketing campaigns are currently active?",
                "How many active products and services are in the catalog?",
                "How much open pipeline vs won revenue do we have?",
                "What should be my top CRM priority today?",
                "Give me an executive overview of CRM health"
        ));

        if (isManager) {
            pool.add("Who is the top performer by won revenue?");
            pool.add("Who converted the most leads on the team?");
        }
        if (isAdmin) {
            pool.add("How much invoiced revenue is collected vs outstanding?");
            pool.add("How many overdue invoices and accepted quotations exist?");
        }

        List<String> fresh = pool.stream()
                .filter(q -> !excluded.contains(normalize(q)))
                .limit(3)
                .toList();

        if (!fresh.isEmpty()) {
            return fresh;
        }

        return pool.stream()
                .filter(q -> !normalize(q).equals(currentNormalized))
                .limit(3)
                .toList();
    }

    private String normalize(String input) {
        return input == null ? "" : input.trim().toLowerCase(Locale.ROOT);
    }

    private String buildFallbackAnswer(String message, String scopeLabel, CrmMetricsSnapshot s) {
        String q = normalize(message);
        LeadReportResponse leads = s.leads;
        SalesReportResponse sales = s.sales;
        BillingReportResponse billing = s.billing;

        if ((q.contains("billing") || q.contains("invoice") || q.contains("quotation") || q.contains("outstanding") || q.contains("collected"))
                && billing != null) {
            return String.format(
                    "[Scope: %s] Billing summary: %d quotations (%d accepted) · %d invoices (%d paid, %d overdue) · $%s collected vs $%s outstanding (total invoiced $%s).",
                    scopeLabel, billing.getTotalQuotations(), billing.getAcceptedQuotations(),
                    billing.getTotalInvoices(), billing.getPaidInvoices(), billing.getOverdueInvoices(),
                    billing.getTotalCollectedAmount(), billing.getTotalOutstandingAmount(), billing.getTotalInvoicedAmount()
            );
        }

        if (q.contains("top performer") || q.contains("who converted") || q.contains("most leads on the team")) {
            if (s.teamPerf.isEmpty()) {
                return "[Scope: " + scopeLabel + "] No team performance metrics found yet.";
            }
            EmployeeReportResponse best = q.contains("lead")
                    ? s.teamPerf.stream().max(Comparator.comparingLong(EmployeeReportResponse::getLeadsConverted)).orElse(s.teamPerf.get(0))
                    : s.teamPerf.stream().max(Comparator.comparing(EmployeeReportResponse::getWonRevenue)).orElse(s.teamPerf.get(0));
            return String.format(
                    "[Scope: %s] Top contributor: %s (%s) — %d leads converted out of %d assigned, %d deals won worth $%s.",
                    scopeLabel, best.getFullName(), best.getRole(), best.getLeadsConverted(),
                    best.getLeadsAssigned(), best.getDealsWon(), best.getWonRevenue()
            );
        }

        if (q.contains("contact")) {
            return String.format("[Scope: %s] There are currently %d active contacts in your CRM scope.", scopeLabel, s.activeContacts);
        }

        if (q.contains("company") || q.contains("companies")) {
            return String.format("[Scope: %s] You are tracking %d active customer companies in your scope.", scopeLabel, s.activeCompanies);
        }

        if (q.contains("campaign")) {
            return String.format("[Scope: %s] Marketing overview: %d active campaign(s) out of %d total campaigns in your scope.",
                    scopeLabel, s.activeCampaigns, s.totalCampaigns);
        }

        if (q.contains("product") || q.contains("catalog") || q.contains("service")) {
            return String.format("[Scope: %s] Product & Service catalog currently has %d active items ready for quotations and invoices.",
                    scopeLabel, s.activeProducts);
        }

        if (q.contains("source")) {
            String topSources = leads.getBySource() == null || leads.getBySource().isEmpty()
                    ? "No lead sources recorded yet"
                    : leads.getBySource().stream()
                            .map(item -> item.getLabel() + " (" + item.getCount() + ")")
                            .collect(Collectors.joining(", "));
            return String.format("[Scope: %s] Leads by acquisition source: %s.", scopeLabel, topSources);
        }

        if (q.contains("highest deal value") || q.contains("proposal") || q.contains("negotiation")) {
            if (sales.getByStage() == null || sales.getByStage().isEmpty()) {
                return "[Scope: " + scopeLabel + "] No deal pipeline stage data recorded yet.";
            }
            if (q.contains("proposal") || q.contains("negotiation")) {
                long propCount = countStage(sales.getByStage(), "PROPOSAL");
                long negCount = countStage(sales.getByStage(), "NEGOTIATION");
                return String.format("[Scope: %s] Late-stage deals: %d in PROPOSAL and %d in NEGOTIATION.", scopeLabel, propCount, negCount);
            }
            ReportBreakdownItem topStage = sales.getByStage().stream()
                    .max(Comparator.comparing(ReportBreakdownItem::getAmount))
                    .orElse(sales.getByStage().get(0));
            return String.format("[Scope: %s] Highest-value stage is %s with %d deal(s) totaling $%s.",
                    scopeLabel, topStage.getLabel(), topStage.getCount(), topStage.getAmount());
        }

        if (q.contains("stage") || q.contains("breakdown")) {
            String stages = sales.getByStage() == null || sales.getByStage().isEmpty()
                    ? "No deal stages recorded yet"
                    : sales.getByStage().stream()
                            .map(item -> item.getLabel() + ": " + item.getCount() + " deals ($" + item.getAmount() + ")")
                            .collect(Collectors.joining(" | "));
            return String.format("[Scope: %s] Deals by pipeline stage: %s.", scopeLabel, stages);
        }

        if (q.contains("average") || q.contains("size") || q.contains("closed")) {
            return String.format(
                    "[Scope: %s] Average won deal size is $%s across %d won deal(s) ($%s total won revenue, %d lost deal(s), %.1f%% win rate).",
                    scopeLabel, sales.getAverageWonDealSize(), sales.getWonDeals(), sales.getWonRevenue(),
                    sales.getLostDeals(), sales.getWinRatePercent()
            );
        }

        if (q.contains("lost")) {
            return String.format(
                    "[Scope: %s] Closed-lost summary: %d lost lead(s) out of %d total leads, and %d lost deal(s) out of %d total deals.",
                    scopeLabel, leads.getLostLeads(), leads.getTotalLeads(), sales.getLostDeals(), sales.getTotalDeals()
            );
        }

        if (q.contains("compare") || (q.contains("conversion") && q.contains("win rate"))) {
            return String.format(
                    "[Scope: %s] Funnel efficiency: Lead conversion rate is %.1f%% (%d/%d leads) while Deal win rate is %.1f%% (%d won vs %d lost).",
                    scopeLabel, leads.getConversionRatePercent(), leads.getConvertedLeads(), leads.getTotalLeads(),
                    sales.getWinRatePercent(), sales.getWonDeals(), sales.getLostDeals()
            );
        }

        if (q.contains("priority") || q.contains("today")) {
            return String.format(
                    "[Scope: %s] Top CRM priorities today: (1) Clear %d overdue task(s) and %d SLA-breached ticket(s); (2) Contact %d NEW leads & convert %d qualified lead(s); (3) Advance %d open deal(s) worth $%s; (4) Prepare for %d upcoming meeting(s).",
                    scopeLabel, s.overdueTasks, s.slaBreachedTickets, leads.getNewLeads(), leads.getQualifiedLeads(),
                    sales.getOpenDeals(), sales.getOpenPipelineValue(), s.scheduledMeetings
            );
        }

        if (q.contains("status") || q.contains("distribution") || q.contains("new lead") || q.contains("untouched")) {
            return String.format(
                    "[Scope: %s] Lead breakdown (%d total): %d New, %d Contacted, %d Qualified, %d Converted, %d Lost.",
                    scopeLabel, leads.getTotalLeads(), leads.getNewLeads(), leads.getContactedLeads(),
                    leads.getQualifiedLeads(), leads.getConvertedLeads(), leads.getLostLeads()
            );
        }

        if (q.contains("task")) {
            return String.format(
                    "[Scope: %s] Tasks status: %d pending, %d overdue needing immediate attention, and %d completed.",
                    scopeLabel, s.pendingTasks, s.overdueTasks, s.completedTasks
            );
        }

        if (q.contains("meeting")) {
            return String.format(
                    "[Scope: %s] Meetings summary: %d upcoming scheduled meeting(s) and %d completed meeting(s).",
                    scopeLabel, s.scheduledMeetings, s.completedMeetings
            );
        }

        if (q.contains("ticket") || q.contains("sla")) {
            return String.format(
                    "[Scope: %s] Support tickets: %d open, %d SLA-breached, and %d resolved.",
                    scopeLabel, s.openTickets, s.slaBreachedTickets, s.resolvedTickets
            );
        }

        if (q.contains("lead") || q.contains("conversion") || q.contains("qualified")) {
            return String.format(
                    "[Scope: %s] You currently have %d total leads (%d new, %d qualified, %d converted) with a %.1f%% conversion rate.",
                    scopeLabel, leads.getTotalLeads(), leads.getNewLeads(), leads.getQualifiedLeads(),
                    leads.getConvertedLeads(), leads.getConversionRatePercent()
            );
        }

        if (q.contains("deal") || q.contains("pipeline") || q.contains("revenue") || q.contains("sales") || q.contains("win")) {
            return String.format(
                    "[Scope: %s] Pipeline summary: %d total deals (%d open worth $%s, %d won worth $%s) at a %.1f%% win rate.",
                    scopeLabel, sales.getTotalDeals(), sales.getOpenDeals(), sales.getOpenPipelineValue(),
                    sales.getWonDeals(), sales.getWonRevenue(), sales.getWinRatePercent()
            );
        }

        return String.format(
                "[Scope: %s] CRM Health: %d leads (%.1f%% converted) · %d open deals ($%s) · $%s won · %d contacts · %d companies · %d overdue tasks · %d SLA tickets · %d upcoming meetings.",
                scopeLabel, leads.getTotalLeads(), leads.getConversionRatePercent(),
                sales.getOpenDeals(), sales.getOpenPipelineValue(), sales.getWonRevenue(),
                s.activeContacts, s.activeCompanies, s.overdueTasks, s.slaBreachedTickets, s.scheduledMeetings
        );
    }

    private long countStage(List<ReportBreakdownItem> stages, String stageName) {
        return stages.stream()
                .filter(i -> stageName.equalsIgnoreCase(i.getLabel()))
                .mapToLong(ReportBreakdownItem::getCount)
                .sum();
    }

    private record CrmMetricsSnapshot(
            LeadReportResponse leads,
            SalesReportResponse sales,
            BillingReportResponse billing,
            List<EmployeeReportResponse> teamPerf,
            long overdueTasks,
            long pendingTasks,
            long completedTasks,
            long slaBreachedTickets,
            long openTickets,
            long resolvedTickets,
            long scheduledMeetings,
            long completedMeetings,
            long activeContacts,
            long activeCompanies,
            long totalCampaigns,
            long activeCampaigns,
            long activeProducts
    ) {}
}
