package com.crm.backend.modules.module18_ai_integration.service;

import com.crm.backend.common.exception.CrmException;
import com.crm.backend.integration.ai.AiProvider;
import com.crm.backend.modules.module03_lead_management.entity.Lead;
import com.crm.backend.modules.module03_lead_management.repository.LeadRepository;
import com.crm.backend.modules.module04_contact_management.entity.Contact;
import com.crm.backend.modules.module04_contact_management.repository.ContactRepository;
import com.crm.backend.modules.module18_ai_integration.dto.EmailDraftRequest;
import com.crm.backend.modules.module18_ai_integration.dto.EmailDraftResponse;
import com.crm.backend.modules.module18_ai_integration.entity.AiFeatureType;
import com.crm.backend.modules.module18_ai_integration.guard.AiPermissionGuard;
import com.crm.backend.security.principal.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class EmailGenerationService {

    private static final String HUMAN_REVIEW_DISCLAIMER =
            "AI-generated draft — please review details, pricing, and commitments before sending.";

    private final ContactRepository contactRepository;
    private final LeadRepository leadRepository;
    private final AiPermissionGuard permissionGuard;
    private final AiProvider aiProvider;
    private final AiInteractionRecorder interactionRecorder;

    @Transactional
    public EmailDraftResponse draftEmail(EmailDraftRequest request, CustomUserDetails actor) {
        if (request.getContactId() == null && request.getLeadId() == null) {
            throw CrmException.badRequest("Please select either a Contact or a Lead for the email draft");
        }

        String recipientName;
        String recipientEmail;
        String company;
        String entityType;
        Long entityId;

        if (request.getContactId() != null) {
            Contact contact = contactRepository.findByIdWithDetails(request.getContactId())
                    .orElseThrow(() -> CrmException.notFound("Contact not found"));
            permissionGuard.assertCanAccessContact(actor, contact);
            recipientName = contact.getFullName();
            recipientEmail = contact.getEmail();
            company = contact.getCompanyName() != null ? contact.getCompanyName() : "your team";
            entityType = "CONTACT";
            entityId = contact.getId();
        } else {
            Lead lead = leadRepository.findByIdWithDetails(request.getLeadId())
                    .orElseThrow(() -> CrmException.notFound("Lead not found"));
            permissionGuard.assertCanAccessLead(actor, lead);
            recipientName = (lead.getFirstName() + " " + lead.getLastName()).trim();
            recipientEmail = lead.getEmail() != null ? lead.getEmail() : "";
            company = lead.getCompanyName() != null ? lead.getCompanyName() : "your organization";
            entityType = "LEAD";
            entityId = lead.getId();
        }

        String tone = request.getTone().trim().toUpperCase();
        String intent = request.getIntent().trim();
        String subject = buildSubject(company, intent);

        String fallbackBody = buildTemplateBody(recipientName, company, tone, intent, actor.getFullName());
        String prompt = String.format(
                "Write a %s B2B CRM email body (without Subject line) from %s to %s at %s. Goal: %s",
                tone, actor.getFullName(), recipientName, company, intent
        );

        String body = aiProvider.generateText(
                "You write clear, accurate B2B CRM emails. Never invent discounts or deadlines not in the prompt.",
                prompt
        ).orElse(fallbackBody);

        String mode = aiProvider.getProviderModeLabel();

        interactionRecorder.record(
                actor.getId(),
                AiFeatureType.EMAIL_DRAFT,
                entityType,
                entityId,
                "Draft (" + tone + "): " + intent,
                subject + "\n" + body,
                mode
        );

        return EmailDraftResponse.builder()
                .recipientName(recipientName)
                .recipientEmail(recipientEmail)
                .subject(subject)
                .body(body)
                .disclaimer(HUMAN_REVIEW_DISCLAIMER)
                .providerMode(mode)
                .build();
    }

    private String buildSubject(String company, String intent) {
        String shortIntent = intent.length() > 55 ? intent.substring(0, 52) + "..." : intent;
        return "Following up regarding " + shortIntent + " — " + company;
    }

    private String buildTemplateBody(
            String recipientName,
            String company,
            String tone,
            String intent,
            String senderName
    ) {
        String greeting = "FRIENDLY".equals(tone)
                ? "Hi " + recipientName + ",\n\nHope your week is going well!"
                : "Hello " + recipientName + ",";

        String closing = "CONCISE".equals(tone)
                ? "Let me know if tomorrow works for a quick 10-minute call.\n\nBest,\n" + senderName
                : "Please let me know a convenient time to connect and review the next steps for " + company + ".\n\nBest regards,\n" + senderName;

        return greeting + "\n\n"
                + "I am reaching out regarding " + intent + " for " + company + ". "
                + "I would be glad to walk through the details, answer any questions, and align on priorities.\n\n"
                + closing;
    }
}
