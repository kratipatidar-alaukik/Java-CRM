package com.crm.backend.modules.module07_task_followup.controller;

import com.crm.backend.common.dto.ApiResponse;
import com.crm.backend.common.dto.PagedResponse;
import com.crm.backend.modules.module07_task_followup.dto.followup.FollowUpRequest;
import com.crm.backend.modules.module07_task_followup.dto.followup.FollowUpResponse;
import com.crm.backend.modules.module07_task_followup.entity.FollowUpType;
import com.crm.backend.modules.module07_task_followup.service.FollowUpService;
import com.crm.backend.security.principal.CustomUserDetails;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/follow-ups")
@RequiredArgsConstructor
@Tag(name = "Follow-ups", description = "Schedule and complete customer follow-ups")
public class FollowUpController {

    private final FollowUpService followUpService;

    @PostMapping
    @Operation(summary = "Schedule a new follow-up")
    public ResponseEntity<ApiResponse<FollowUpResponse>> createFollowUp(
            @Valid @RequestBody FollowUpRequest request,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            HttpServletRequest httpRequest
    ) {
        FollowUpResponse created = followUpService.createFollowUp(request, currentUser, extractClientIp(httpRequest));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Follow-up scheduled", created));
    }

    @GetMapping
    @Operation(summary = "List follow-ups within your hierarchy")
    public ResponseEntity<ApiResponse<PagedResponse<FollowUpResponse>>> listFollowUps(
            @RequestParam(required = false) FollowUpType type,
            @RequestParam(required = false) Long contactId,
            @RequestParam(required = false) Long leadId,
            @RequestParam(required = false) Long dealId,
            @RequestParam(required = false) Boolean completedOnly,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal CustomUserDetails currentUser
    ) {
        Pageable pageable = PageRequest.of(page, Math.min(size, 100), Sort.by("scheduledAt").ascending());
        return ResponseEntity.ok(ApiResponse.ok(
                followUpService.listFollowUps(type, contactId, leadId, dealId, completedOnly, pageable, currentUser)
        ));
    }

    @PatchMapping("/{id}/complete")
    @Operation(summary = "Mark a follow-up as completed")
    public ResponseEntity<ApiResponse<FollowUpResponse>> completeFollowUp(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            HttpServletRequest httpRequest
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Follow-up completed",
                followUpService.completeFollowUp(id, currentUser, extractClientIp(httpRequest))
        ));
    }

    private String extractClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}