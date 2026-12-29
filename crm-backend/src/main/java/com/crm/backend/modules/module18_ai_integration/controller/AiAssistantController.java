package com.crm.backend.modules.module18_ai_integration.controller;

import com.crm.backend.common.dto.ApiResponse;
import com.crm.backend.modules.module18_ai_integration.dto.AiChatRequest;
import com.crm.backend.modules.module18_ai_integration.dto.AiChatResponse;
import com.crm.backend.modules.module18_ai_integration.dto.AiInteractionHistoryResponse;
import com.crm.backend.modules.module18_ai_integration.dto.EmailDraftRequest;
import com.crm.backend.modules.module18_ai_integration.dto.EmailDraftResponse;
import com.crm.backend.modules.module18_ai_integration.dto.FollowUpSuggestionResponse;
import com.crm.backend.modules.module18_ai_integration.dto.LeadScoreResponse;
import com.crm.backend.modules.module18_ai_integration.dto.SummaryResponse;
import com.crm.backend.modules.module18_ai_integration.service.AiInteractionRecorder;
import com.crm.backend.modules.module18_ai_integration.service.ChatbotService;
import com.crm.backend.modules.module18_ai_integration.service.EmailGenerationService;
import com.crm.backend.modules.module18_ai_integration.service.FollowUpSuggestionService;
import com.crm.backend.modules.module18_ai_integration.service.LeadScoringService;
import com.crm.backend.modules.module18_ai_integration.service.SummaryAssistantService;
import com.crm.backend.security.principal.CustomUserDetails;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/ai")
@RequiredArgsConstructor
@Tag(name = "AI Assistant", description = "RBAC-scoped AI chatbot, lead scoring, follow-up suggestions, email drafting, and summaries")
public class AiAssistantController {

    private final ChatbotService chatbotService;
    private final LeadScoringService leadScoringService;
    private final FollowUpSuggestionService followUpSuggestionService;
    private final EmailGenerationService emailGenerationService;
    private final SummaryAssistantService summaryAssistantService;
    private final AiInteractionRecorder interactionRecorder;

    @PostMapping("/chat")
    @Operation(summary = "Ask the RBAC-scoped CRM AI Assistant")
    public ResponseEntity<ApiResponse<AiChatResponse>> chat(
            @Valid @RequestBody AiChatRequest request,
            @AuthenticationPrincipal CustomUserDetails currentUser
    ) {
        return ResponseEntity.ok(ApiResponse.ok(chatbotService.chat(request, currentUser)));
    }

    @GetMapping("/leads/{leadId}/score")
    @Operation(summary = "Compute AI lead score and next-step recommendation")
    public ResponseEntity<ApiResponse<LeadScoreResponse>> scoreLead(
            @PathVariable Long leadId,
            @AuthenticationPrincipal CustomUserDetails currentUser
    ) {
        return ResponseEntity.ok(ApiResponse.ok(leadScoringService.scoreLead(leadId, currentUser)));
    }

    @GetMapping("/follow-up")
    @Operation(summary = "Suggest next best follow-up for a lead, deal, or contact")
    public ResponseEntity<ApiResponse<FollowUpSuggestionResponse>> suggestFollowUp(
            @RequestParam String entityType,
            @RequestParam Long entityId,
            @AuthenticationPrincipal CustomUserDetails currentUser
    ) {
        return ResponseEntity.ok(ApiResponse.ok(followUpSuggestionService.suggest(entityType, entityId, currentUser)));
    }

    @PostMapping("/email-draft")
    @Operation(summary = "Generate an AI-assisted email draft (human review required)")
    public ResponseEntity<ApiResponse<EmailDraftResponse>> draftEmail(
            @Valid @RequestBody EmailDraftRequest request,
            @AuthenticationPrincipal CustomUserDetails currentUser
    ) {
        return ResponseEntity.ok(ApiResponse.ok(emailGenerationService.draftEmail(request, currentUser)));
    }

    @GetMapping("/meetings/{meetingId}/summary")
    @Operation(summary = "Summarize meeting details and action items")
    public ResponseEntity<ApiResponse<SummaryResponse>> summarizeMeeting(
            @PathVariable Long meetingId,
            @AuthenticationPrincipal CustomUserDetails currentUser
    ) {
        return ResponseEntity.ok(ApiResponse.ok(summaryAssistantService.summarizeMeeting(meetingId, currentUser)));
    }

    @GetMapping("/tickets/{ticketId}/suggest-reply")
    @Operation(summary = "Suggest a customer support reply draft for a ticket")
    public ResponseEntity<ApiResponse<SummaryResponse>> suggestTicketReply(
            @PathVariable Long ticketId,
            @AuthenticationPrincipal CustomUserDetails currentUser
    ) {
        return ResponseEntity.ok(ApiResponse.ok(summaryAssistantService.suggestTicketReply(ticketId, currentUser)));
    }

    @GetMapping("/reports/summary")
    @Operation(summary = "Generate an executive AI summary of the user's scoped CRM metrics")
    public ResponseEntity<ApiResponse<SummaryResponse>> summarizeReports(
            @AuthenticationPrincipal CustomUserDetails currentUser
    ) {
        return ResponseEntity.ok(ApiResponse.ok(summaryAssistantService.summarizeReport(currentUser)));
    }

    @GetMapping("/history")
    @Operation(summary = "Get recent AI assistant interactions for the current user")
    public ResponseEntity<ApiResponse<List<AiInteractionHistoryResponse>>> history(
            @RequestParam(defaultValue = "15") int limit,
            @AuthenticationPrincipal CustomUserDetails currentUser
    ) {
        return ResponseEntity.ok(ApiResponse.ok(interactionRecorder.getRecentHistory(currentUser.getId(), limit)));
    }
}
