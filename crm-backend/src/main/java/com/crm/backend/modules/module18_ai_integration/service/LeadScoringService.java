package com.crm.backend.modules.module18_ai_integration.service;

import com.crm.backend.common.exception.CrmException;
import com.crm.backend.integration.ai.AiProvider;
import com.crm.backend.modules.module01_auth_user_management.entity.RoleName;
import com.crm.backend.modules.module01_auth_user_management.repository.UserRepository;
import com.crm.backend.modules.module03_lead_management.entity.Lead;
import com.crm.backend.modules.module03_lead_management.entity.LeadPriority;
import com.crm.backend.modules.module03_lead_management.entity.LeadStatus;
import com.crm.backend.modules.module03_lead_management.repository.LeadRepository;
import com.crm.backend.modules.module07_task_followup.repository.TaskRepository;
import com.crm.backend.modules.module09_activity_management.repository.ActivityRepository;
import com.crm.backend.modules.module18_ai_integration.dto.LeadScoreResponse;
import com.crm.backend.modules.module18_ai_integration.entity.AiFeatureType;
import com.crm.backend.modules.module18_ai_integration.entity.AiLeadScore;
import com.crm.backend.modules.module18_ai_integration.guard.AiPermissionGuard;
import com.crm.backend.modules.module18_ai_integration.repository.AiLeadScoreRepository;
import com.crm.backend.security.principal.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class LeadScoringService {

    private final LeadRepository leadRepository;
    private final ActivityRepository activityRepository;
    private final TaskRepository taskRepository;
    private final AiLeadScoreRepository aiLeadScoreRepository;
    private final UserRepository userRepository;
    private final AiPermissionGuard permissionGuard;
    private final AiProvider aiProvider;
    private final AiInteractionRecorder interactionRecorder;

    @Transactional
    public LeadScoreResponse scoreLead(Long leadId, CustomUserDetails actor) {
        Lead lead = leadRepository.findByIdWithDetails(leadId)
                .orElseThrow(() -> CrmException.notFound("Lead not found"));
        permissionGuard.assertCanAccessLead(actor, lead);

        int score = 20;
        List<String> factors = new ArrayList<>();

        if (lead.getEmail() != null && !lead.getEmail().isBlank()) {
            score += 10;
            factors.add("+10 Verified work email on file");
        }
        if (lead.getPhone() != null && !lead.getPhone().isBlank()) {
            score += 8;
            factors.add("+8 Direct phone contact available");
        }
        if (lead.getCompanyName() != null && !lead.getCompanyName().isBlank()) {
            score += 10;
            factors.add("+10 Company organization identified (" + lead.getCompanyName() + ")");
        }
        if (lead.getJobTitle() != null && !lead.getJobTitle().isBlank()) {
            score += 7;
            factors.add("+7 Decision-maker title recorded (" + lead.getJobTitle() + ")");
        }

        score += switch (lead.getStatus()) {
            case QUALIFIED -> {
                factors.add("+25 Lead is in QUALIFIED stage");
                yield 25;
            }
            case CONVERTED -> {
                factors.add("+30 Lead already converted into pipeline opportunity");
                yield 30;
            }
            case CONTACTED -> {
                factors.add("+15 Initial outreach completed (CONTACTED)");
                yield 15;
            }
            case NEW -> {
                factors.add("+5 Newly captured lead awaiting first contact");
                yield 5;
            }
            case UNQUALIFIED, LOST -> {
                factors.add("-15 Lead marked " + lead.getStatus().name());
                yield -15;
            }
        };

        if (lead.getPriority() == LeadPriority.URGENT || lead.getPriority() == LeadPriority.HIGH) {
            score += 12;
            factors.add("+12 Priority flagged as " + lead.getPriority().name());
        }

        boolean excludeSuperAdmin = actor.getRoleName() != RoleName.SUPER_ADMIN;
        long activityCount = activityRepository.searchActivities(
                null, null, null, null, lead.getId(), null, null, null, null, null, null, excludeSuperAdmin, PageRequest.of(0, 1)
        ).getTotalElements();
        if (activityCount > 0) {
            int activityBonus = (int) Math.min(15, activityCount * 5);
            score += activityBonus;
            factors.add("+" + activityBonus + " Logged engagement (" + activityCount + " activities)");
        }

        long taskCount = taskRepository.searchTasks(
                null, null, null, null, lead.getId(), null, null, null, null, excludeSuperAdmin, PageRequest.of(0, 1)
        ).getTotalElements();
        if (taskCount > 0) {
            score += 5;
            factors.add("+5 Active follow-up tasks scheduled (" + taskCount + ")");
        }

        score = Math.max(5, Math.min(99, score));
        String tier = score >= 75 ? "HOT" : (score >= 45 ? "WARM" : "COLD");

        String leadName = (lead.getFirstName() + " " + lead.getLastName()).trim();
        String fallbackRecommendation = buildFallbackRecommendation(lead, score, tier, activityCount);
        String promptSummary = String.format(
                "Lead=%s, Company=%s, Status=%s, Priority=%s, Score=%d/100 (%s), Activities=%d, Tasks=%d",
                leadName, lead.getCompanyName(), lead.getStatus(), lead.getPriority(), score, tier, activityCount, taskCount
        );

        String recommendation = aiProvider.generateText(
                "You are a concise B2B CRM sales strategist. Give a 2-sentence recommended next action for this lead.",
                promptSummary
        ).orElse(fallbackRecommendation);

        String providerMode = aiProvider.isLiveModelConfigured() ? "GEMINI_LIVE" : "CRM_SMART_ENGINE";

        AiLeadScore entity = aiLeadScoreRepository.findByLeadId(lead.getId()).orElseGet(AiLeadScore::new);
        entity.setLead(lead);
        entity.setScore(score);
        entity.setTier(tier);
        entity.setFactorsJson(String.join(" | ", factors));
        entity.setRecommendation(recommendation);
        entity.setProviderMode(providerMode);
        entity.setScoredBy(userRepository.findById(actor.getId()).orElse(null));
        aiLeadScoreRepository.save(entity);

        interactionRecorder.record(
                actor.getId(),
                AiFeatureType.LEAD_SCORE,
                "LEAD",
                lead.getId(),
                "Score lead #" + lead.getId() + " (" + leadName + ")",
                "Score " + score + "/100 [" + tier + "] - " + recommendation,
                providerMode
        );

        return LeadScoreResponse.builder()
                .leadId(lead.getId())
                .leadName(leadName)
                .score(score)
                .tier(tier)
                .factors(factors)
                .recommendation(recommendation)
                .providerMode(providerMode)
                .build();
    }

    private String buildFallbackRecommendation(Lead lead, int score, String tier, long activityCount) {
        if (lead.getStatus() == LeadStatus.LOST || lead.getStatus() == LeadStatus.UNQUALIFIED) {
            return "Keep in low-touch nurture or archive unless new inbound intent appears.";
        }
        if ("HOT".equals(tier)) {
            return "High-intent " + tier + " lead (" + score + "/100). Schedule a discovery/demo call within 24 hours and prepare a qualified deal conversion.";
        }
        if (activityCount == 0) {
            return "Warm prospect with no logged touchpoints yet. Send an introductory email and log an initial qualification call.";
        }
        return "Continue multi-touch follow-up focused on confirming budget, timeline, and decision authority before moving to proposal.";
    }
}
