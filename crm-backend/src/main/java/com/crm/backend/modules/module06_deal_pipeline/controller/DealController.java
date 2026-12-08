package com.crm.backend.modules.module06_deal_pipeline.controller;

import com.crm.backend.common.dto.ApiResponse;
import com.crm.backend.common.dto.PagedResponse;
import com.crm.backend.modules.module06_deal_pipeline.dto.CreateDealRequest;
import com.crm.backend.modules.module06_deal_pipeline.dto.DealAssignRequest;
import com.crm.backend.modules.module06_deal_pipeline.dto.DealResponse;
import com.crm.backend.modules.module06_deal_pipeline.dto.DealStageHistoryResponse;
import com.crm.backend.modules.module06_deal_pipeline.dto.DealStageUpdateRequest;
import com.crm.backend.modules.module06_deal_pipeline.dto.PipelineSummaryResponse;
import com.crm.backend.modules.module06_deal_pipeline.dto.UpdateDealRequest;
import com.crm.backend.modules.module06_deal_pipeline.entity.DealStage;
import com.crm.backend.modules.module06_deal_pipeline.service.DealService;
import com.crm.backend.modules.module06_deal_pipeline.service.DealStageHistoryService;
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

import java.util.List;

@RestController
@RequestMapping("/api/v1/deals")
@RequiredArgsConstructor
@Tag(name = "Deals", description = "Sales pipeline, Kanban summary, and deal management endpoints")
public class DealController {

    private final DealService dealService;
    private final DealStageHistoryService dealStageHistoryService;

    @PostMapping
    @Operation(summary = "Create a new deal")
    public ResponseEntity<ApiResponse<DealResponse>> createDeal(
            @Valid @RequestBody CreateDealRequest request,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            HttpServletRequest httpRequest
    ) {
        DealResponse created = dealService.createDeal(request, currentUser, extractClientIp(httpRequest));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Deal created successfully", created));
    }

    @GetMapping
    @Operation(summary = "Search and filter deals")
    public ResponseEntity<ApiResponse<PagedResponse<DealResponse>>> listDeals(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) DealStage stage,
            @RequestParam(required = false) Long companyId,
            @RequestParam(required = false) Long assignedToId,
            @RequestParam(required = false) Boolean archived,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir,
            @AuthenticationPrincipal CustomUserDetails currentUser
    ) {
        Sort sort = "asc".equalsIgnoreCase(sortDir)
                ? Sort.by(sortBy).ascending()
                : Sort.by(sortBy).descending();
        Pageable pageable = PageRequest.of(page, Math.min(size, 100), sort);

        return ResponseEntity.ok(ApiResponse.ok(
                dealService.listDeals(search, stage, companyId, assignedToId, archived, pageable, currentUser)
        ));
    }

    @GetMapping("/pipeline-summary")
    @Operation(summary = "Get deal count and total value per pipeline stage (Kanban summary)")
    public ResponseEntity<ApiResponse<List<PipelineSummaryResponse>>> getPipelineSummary(
            @AuthenticationPrincipal CustomUserDetails currentUser
    ) {
        return ResponseEntity.ok(ApiResponse.ok(dealService.getPipelineSummary(currentUser)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get deal details by ID")
    public ResponseEntity<ApiResponse<DealResponse>> getDealById(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails currentUser
    ) {
        return ResponseEntity.ok(ApiResponse.ok(dealService.getDealById(id, currentUser)));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update deal details")
    public ResponseEntity<ApiResponse<DealResponse>> updateDeal(
            @PathVariable Long id,
            @Valid @RequestBody UpdateDealRequest request,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            HttpServletRequest httpRequest
    ) {
        DealResponse updated = dealService.updateDeal(id, request, currentUser, extractClientIp(httpRequest));
        return ResponseEntity.ok(ApiResponse.ok("Deal updated successfully", updated));
    }

    @PatchMapping("/{id}/stage")
    @Operation(summary = "Move a deal to another pipeline stage")
    public ResponseEntity<ApiResponse<DealResponse>> updateStage(
            @PathVariable Long id,
            @Valid @RequestBody DealStageUpdateRequest request,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            HttpServletRequest httpRequest
    ) {
        DealResponse updated = dealService.updateStage(id, request, currentUser, extractClientIp(httpRequest));
        return ResponseEntity.ok(ApiResponse.ok("Deal stage updated", updated));
    }

    @GetMapping("/{id}/stage-history")
    @Operation(summary = "Get stage transition history for a deal")
    public ResponseEntity<ApiResponse<List<DealStageHistoryResponse>>> getStageHistory(
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(ApiResponse.ok(dealStageHistoryService.getStageHistory(id)));
    }

    @PatchMapping("/{id}/assign")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'TEAM_LEAD')")
    @Operation(summary = "Assign or reassign a deal to a user")
    public ResponseEntity<ApiResponse<DealResponse>> assignDeal(
            @PathVariable Long id,
            @Valid @RequestBody DealAssignRequest request,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            HttpServletRequest httpRequest
    ) {
        DealResponse updated = dealService.assignDeal(id, request, currentUser, extractClientIp(httpRequest));
        return ResponseEntity.ok(ApiResponse.ok("Deal assigned successfully", updated));
    }

    @PatchMapping("/{id}/archive")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'TEAM_LEAD')")
    @Operation(summary = "Archive or restore a deal")
    public ResponseEntity<ApiResponse<DealResponse>> archiveDeal(
            @PathVariable Long id,
            @RequestParam(defaultValue = "true") boolean archive,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            HttpServletRequest httpRequest
    ) {
        DealResponse updated = dealService.archiveDeal(id, archive, currentUser, extractClientIp(httpRequest));
        String msg = archive ? "Deal archived successfully" : "Deal restored successfully";
        return ResponseEntity.ok(ApiResponse.ok(msg, updated));
    }

    private String extractClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}