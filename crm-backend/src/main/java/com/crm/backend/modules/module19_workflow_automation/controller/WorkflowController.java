package com.crm.backend.modules.module19_workflow_automation.controller;

import com.crm.backend.common.dto.ApiResponse;
import com.crm.backend.common.dto.PagedResponse;
import com.crm.backend.modules.module19_workflow_automation.dto.WorkflowExecutionLogResponse;
import com.crm.backend.modules.module19_workflow_automation.dto.WorkflowRuleRequest;
import com.crm.backend.modules.module19_workflow_automation.dto.WorkflowRuleResponse;
import com.crm.backend.modules.module19_workflow_automation.entity.WorkflowTriggerType;
import com.crm.backend.modules.module19_workflow_automation.service.WorkflowService;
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
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/workflows")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
@Tag(name = "Workflow Automation", description = "Automation rules, execution engine, and execution logs")
public class WorkflowController {

    private final WorkflowService workflowService;

    @PostMapping("/rules")
    @Operation(summary = "Create a workflow automation rule")
    public ResponseEntity<ApiResponse<WorkflowRuleResponse>> createRule(
            @Valid @RequestBody WorkflowRuleRequest request,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            HttpServletRequest httpRequest
    ) {
        WorkflowRuleResponse created = workflowService.createRule(
                request, currentUser, extractClientIp(httpRequest)
        );
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Workflow rule created", created));
    }

    @GetMapping("/rules")
    @Operation(summary = "List workflow rules")
    public ResponseEntity<ApiResponse<PagedResponse<WorkflowRuleResponse>>> listRules(
            @RequestParam(required = false) WorkflowTriggerType triggerType,
            @RequestParam(required = false) Boolean activeOnly,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        Pageable pageable = PageRequest.of(page, Math.min(size, 100), Sort.by("createdAt").descending());
        return ResponseEntity.ok(ApiResponse.ok(workflowService.listRules(triggerType, activeOnly, pageable)));
    }

    @PutMapping("/rules/{id}")
    @Operation(summary = "Update a workflow rule")
    public ResponseEntity<ApiResponse<WorkflowRuleResponse>> updateRule(
            @PathVariable Long id,
            @Valid @RequestBody WorkflowRuleRequest request,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            HttpServletRequest httpRequest
    ) {
        WorkflowRuleResponse updated = workflowService.updateRule(
                id, request, currentUser, extractClientIp(httpRequest)
        );
        return ResponseEntity.ok(ApiResponse.ok("Workflow rule updated", updated));
    }

    @PatchMapping("/rules/{id}/toggle")
    @Operation(summary = "Enable or disable a workflow rule")
    public ResponseEntity<ApiResponse<WorkflowRuleResponse>> toggleRule(
            @PathVariable Long id,
            @RequestParam boolean active,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            HttpServletRequest httpRequest
    ) {
        WorkflowRuleResponse updated = workflowService.toggleRule(
                id, active, currentUser, extractClientIp(httpRequest)
        );
        return ResponseEntity.ok(ApiResponse.ok("Workflow rule status updated", updated));
    }

    @PostMapping("/rules/{id}/test")
    @Operation(summary = "Manually test-execute a workflow rule")
    public ResponseEntity<ApiResponse<WorkflowExecutionLogResponse>> testRule(
            @PathVariable Long id,
            @RequestParam(required = false) String entityType,
            @RequestParam(required = false) Long entityId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Workflow rule executed",
                workflowService.testExecuteRule(id, entityType, entityId)
        ));
    }

    @GetMapping("/logs")
    @Operation(summary = "View workflow execution history logs")
    public ResponseEntity<ApiResponse<PagedResponse<WorkflowExecutionLogResponse>>> listLogs(
            @RequestParam(required = false) Long ruleId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        Pageable pageable = PageRequest.of(page, Math.min(size, 100), Sort.by("executedAt").descending());
        return ResponseEntity.ok(ApiResponse.ok(workflowService.listExecutionLogs(ruleId, pageable)));
    }

    private String extractClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}