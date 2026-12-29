package com.crm.backend.modules.module18_ai_integration.service;

import com.crm.backend.common.exception.CrmException;
import com.crm.backend.integration.ai.AiProvider;
import com.crm.backend.modules.module01_auth_user_management.entity.RoleName;
import com.crm.backend.modules.module03_lead_management.entity.Lead;
import com.crm.backend.modules.module03_lead_management.repository.LeadRepository;
import com.crm.backend.modules.module04_contact_management.entity.Contact;
import com.crm.backend.modules.module04_contact_management.repository.ContactRepository;
import com.crm.backend.modules.module06_deal_pipeline.entity.Deal;
import com.crm.backend.modules.module06_deal_pipeline.repository.DealRepository;
import com.crm.backend.modules.module07_task_followup.repository.TaskRepository;
import com.crm.backend.modules.module18_ai_integration.dto.FollowUpSuggestionResponse;
import com.crm.backend.modules.module18_ai_integration.entity.AiFeatureType;
import com.crm.backend.modules.module18_ai_integration.guard.AiPermissionGuard;
import com.crm.backend.security.principal.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class FollowUpSuggestionService {

    private final LeadRepository leadRepository;
    private final DealRepository dealRepository;
    private final ContactRepository contactRepository;
    private final TaskRepository taskRepository;
    private final AiPermissionGuard permissionGuard;
    private final AiProvider aiProvider;
    private final AiInteractionRecorder interactionRecorder;

    @Transactional
    public FollowUpSuggestionResponse suggest(String rawEntityType, Long entityId, CustomUserDetails actor) {
        String entityType = rawEntityType == null ? "" : rawEntityType.trim().toUpperCase(Locale.ROOT);
        FollowUpSuggestionResponse response = switch (entityType) {
            case "LEAD" -> suggestForLead(entityId, actor);
            case "DEAL" -> suggestForDeal(entityId, actor);
            case "CONTACT" -> suggestForContact(entityId, actor);
            default -> throw CrmException.badRequest("entityType must be LEAD, DEAL, or CONTACT");
        };

        interactionRecorder.record(
                actor.getId(),
                AiFeatureType.FOLLOW_UP_SUGGESTION,
                response.getEntityType(),
                response.getEntityId(),
                "Follow-up suggestion for " + response.getEntityType() + " #" + response.getEntityId(),
                response.getSuggestedAction() + " (" + response.getSuggestedTiming() + ")",
                response.getProviderMode()
        );

        return response;
    }

    private FollowUpSuggestionResponse suggestForLead(Long leadId, CustomUserDetails actor) {
        Lead lead = leadRepository.findByIdWithDetails(leadId)
                .orElseThrow(() -> CrmException.notFound("Lead not found"));
        permissionGuard.assertCanAccessLead(actor, lead);

        boolean excludeSuperAdmin = actor.getRoleName() != RoleName.SUPER_ADMIN;
        long overdueTasks = taskRepository.searchTasks(
                null, null, null, null, lead.getId(), null, Instant.now(), null, null, excludeSuperAdmin, PageRequest.of(0, 1)
        ).getTotalElements();

        String title = (lead.getFirstName() + " " + lead.getLastName()).trim();
        String suggestedAction;
        String timing;
        String priority;
        if (overdueTasks > 0) {
            suggestedAction = "Resolve " + overdueTasks + " overdue task(s) and place an immediate priority call.";
            timing = "Today within 2 hours";
            priority = "URGENT";
        } else {
            suggestedAction = switch (lead.getStatus()) {
                case NEW -> "Send personalized introduction email + schedule 15-minute discovery call.";
                case CONTACTED -> "Share product deck or pricing overview and confirm pain points.";
                case QUALIFIED -> "Convert lead to Deal and book stakeholder solution demo.";
                case CONVERTED -> "Coordinate handover with Deal pipeline owner and align proposal milestones.";
                case UNQUALIFIED, LOST -> "Schedule 60-day re-engagement check-in if market conditions change.";
            };
            timing = lead.getStatus().name().equals("QUALIFIED") ? "Within 24 hours" : "Within 48 hours";
            priority = lead.getPriority().name();
        }

        String reasoning = aiProvider.generateText(
                "You are a B2B sales assistant. Explain in 2 crisp sentences why this follow-up is recommended.",
                "Lead " + title + " status=" + lead.getStatus() + ", priority=" + lead.getPriority() + ", overdueTasks=" + overdueTasks
        ).orElse("Recommended based on lead status (" + lead.getStatus() + "), priority (" + lead.getPriority() + "), and open task backlog (" + overdueTasks + " overdue).");

        return FollowUpSuggestionResponse.builder()
                .entityType("LEAD")
                .entityId(lead.getId())
                .entityTitle(title)
                .suggestedAction(suggestedAction)
                .suggestedTiming(timing)
                .priority(priority)
                .reasoning(reasoning)
                .providerMode(aiProvider.getProviderModeLabel())
                .build();
    }

    private FollowUpSuggestionResponse suggestForDeal(Long dealId, CustomUserDetails actor) {
        Deal deal = dealRepository.findByIdWithDetails(dealId)
                .orElseThrow(() -> CrmException.notFound("Deal not found"));
        permissionGuard.assertCanAccessDeal(actor, deal);

        String suggestedAction = switch (deal.getStage()) {
            case NEW, CONTACTED -> "Run technical/business qualification call and link decision-maker contacts.";
            case QUALIFIED -> "Draft and send a formal Quotation via Billing -> Quotations.";
            case PROPOSAL -> "Follow up on quotation feedback and address commercial or scope questions.";
            case NEGOTIATION -> "Confirm final contract terms, target close date, and executive sign-off.";
            case WON -> "Generate final Invoice and schedule post-sale customer onboarding meeting.";
            case LOST -> "Log structured lost-reason notes and set a quarterly win-back reminder.";
        };

        String timing = deal.getStage().isClosed() ? "Within 3 business days" : "Within 24 hours";
        String priority = deal.getProbability() >= 60 && !deal.getStage().isClosed() ? "HIGH" : "MEDIUM";

        String reasoning = aiProvider.generateText(
                "You are a deal coach. Give 2 short sentences explaining the next deal closing step.",
                "Deal=" + deal.getName() + ", stage=" + deal.getStage() + ", amount=" + deal.getAmount() + ", prob=" + deal.getProbability() + "%"
        ).orElse("Deal '" + deal.getName() + "' is in " + deal.getStage() + " (" + deal.getProbability() + "% win probability, $" + deal.getAmount() + "). Moving proactively shortens sales cycle time.");

        return FollowUpSuggestionResponse.builder()
                .entityType("DEAL")
                .entityId(deal.getId())
                .entityTitle(deal.getName())
                .suggestedAction(suggestedAction)
                .suggestedTiming(timing)
                .priority(priority)
                .reasoning(reasoning)
                .providerMode(aiProvider.getProviderModeLabel())
                .build();
    }

    private FollowUpSuggestionResponse suggestForContact(Long contactId, CustomUserDetails actor) {
        Contact contact = contactRepository.findByIdWithDetails(contactId)
                .orElseThrow(() -> CrmException.notFound("Contact not found"));
        permissionGuard.assertCanAccessContact(actor, contact);

        boolean excludeSuperAdmin = actor.getRoleName() != RoleName.SUPER_ADMIN;
        long overdueTasks = taskRepository.searchTasks(
                null, null, null, contact.getId(), null, null, Instant.now(), null, null, excludeSuperAdmin, PageRequest.of(0, 1)
        ).getTotalElements();

        String action = overdueTasks > 0
                ? "Complete " + overdueTasks + " overdue contact task(s) and send a status check-in email."
                : "Schedule a relationship check-in call or review open quotations/tickets with " + contact.getFullName() + ".";

        String reasoning = aiProvider.generateText(
                "Give a 2-sentence CRM relationship follow-up rationale.",
                "Contact=" + contact.getFullName() + ", company=" + contact.getCompanyName() + ", overdueTasks=" + overdueTasks
        ).orElse("Based on " + contact.getFullName() + "'s account context (" + (contact.getCompanyName() != null ? contact.getCompanyName() : "Direct Contact") + ") and " + overdueTasks + " overdue task(s).");

        return FollowUpSuggestionResponse.builder()
                .entityType("CONTACT")
                .entityId(contact.getId())
                .entityTitle(contact.getFullName())
                .suggestedAction(action)
                .suggestedTiming(overdueTasks > 0 ? "Today" : "This week")
                .priority(overdueTasks > 0 ? "HIGH" : "MEDIUM")
                .reasoning(reasoning)
                .providerMode(aiProvider.getProviderModeLabel())
                .build();
    }
}
