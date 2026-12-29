package com.crm.backend.modules.module11_campaign_management.controller;

import com.crm.backend.common.dto.ApiResponse;
import com.crm.backend.common.dto.PagedResponse;
import com.crm.backend.modules.module11_campaign_management.dto.AddCampaignMembersRequest;
import com.crm.backend.modules.module11_campaign_management.dto.CampaignMemberResponse;
import com.crm.backend.modules.module11_campaign_management.dto.CampaignResponse;
import com.crm.backend.modules.module11_campaign_management.dto.CampaignStatusUpdateRequest;
import com.crm.backend.modules.module11_campaign_management.dto.CampaignSummaryResponse;
import com.crm.backend.modules.module11_campaign_management.dto.CreateCampaignRequest;
import com.crm.backend.modules.module11_campaign_management.dto.UpdateCampaignRequest;
import com.crm.backend.modules.module11_campaign_management.dto.UpdateMemberStatusRequest;
import com.crm.backend.modules.module11_campaign_management.entity.CampaignMemberStatus;
import com.crm.backend.modules.module11_campaign_management.entity.CampaignStatus;
import com.crm.backend.modules.module11_campaign_management.entity.CampaignType;
import com.crm.backend.modules.module11_campaign_management.service.CampaignService;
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
import org.springframework.web.bind.annotation.DeleteMapping;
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
@RequestMapping("/api/v1/campaigns")
@RequiredArgsConstructor
@Tag(name = "Campaigns", description = "Marketing campaign management, audience targeting, launch, and ROI metrics")
public class CampaignController {

    private final CampaignService campaignService;

    @PostMapping
    @Operation(summary = "Create a new marketing campaign")
    public ResponseEntity<ApiResponse<CampaignResponse>> createCampaign(
            @Valid @RequestBody CreateCampaignRequest request,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            HttpServletRequest httpRequest
    ) {
        CampaignResponse created = campaignService.createCampaign(request, currentUser, extractClientIp(httpRequest));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Campaign created successfully", created));
    }

    @GetMapping
    @Operation(summary = "List and filter campaigns within your hierarchy")
    public ResponseEntity<ApiResponse<PagedResponse<CampaignResponse>>> listCampaigns(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) CampaignStatus status,
            @RequestParam(required = false) CampaignType campaignType,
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
                campaignService.listCampaigns(search, status, campaignType, pageable, currentUser)
        ));
    }

    @GetMapping("/summary")
    @Operation(summary = "Get campaign summary KPIs")
    public ResponseEntity<ApiResponse<CampaignSummaryResponse>> getSummary(
            @AuthenticationPrincipal CustomUserDetails currentUser
    ) {
        return ResponseEntity.ok(ApiResponse.ok(campaignService.getSummary(currentUser)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get campaign details by ID")
    public ResponseEntity<ApiResponse<CampaignResponse>> getCampaignById(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails currentUser
    ) {
        return ResponseEntity.ok(ApiResponse.ok(campaignService.getCampaignById(id, currentUser)));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a campaign")
    public ResponseEntity<ApiResponse<CampaignResponse>> updateCampaign(
            @PathVariable Long id,
            @Valid @RequestBody UpdateCampaignRequest request,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            HttpServletRequest httpRequest
    ) {
        CampaignResponse updated = campaignService.updateCampaign(id, request, currentUser, extractClientIp(httpRequest));
        return ResponseEntity.ok(ApiResponse.ok("Campaign updated successfully", updated));
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Update campaign lifecycle status")
    public ResponseEntity<ApiResponse<CampaignResponse>> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody CampaignStatusUpdateRequest request,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            HttpServletRequest httpRequest
    ) {
        CampaignResponse updated = campaignService.updateCampaignStatus(id, request, currentUser, extractClientIp(httpRequest));
        return ResponseEntity.ok(ApiResponse.ok("Campaign status updated", updated));
    }

    @PostMapping("/{id}/launch")
    @Operation(summary = "Launch campaign and mark targeted members as SENT")
    public ResponseEntity<ApiResponse<CampaignResponse>> launchCampaign(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            HttpServletRequest httpRequest
    ) {
        CampaignResponse launched = campaignService.launchCampaign(id, currentUser, extractClientIp(httpRequest));
        return ResponseEntity.ok(ApiResponse.ok("Campaign launched successfully", launched));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a campaign")
    public ResponseEntity<ApiResponse<Void>> deleteCampaign(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            HttpServletRequest httpRequest
    ) {
        campaignService.deleteCampaign(id, currentUser, extractClientIp(httpRequest));
        return ResponseEntity.ok(ApiResponse.okMessage("Campaign deleted successfully"));
    }

    @GetMapping("/{id}/members")
    @Operation(summary = "List audience members in a campaign")
    public ResponseEntity<ApiResponse<PagedResponse<CampaignMemberResponse>>> listMembers(
            @PathVariable Long id,
            @RequestParam(required = false) CampaignMemberStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal CustomUserDetails currentUser
    ) {
        Pageable pageable = PageRequest.of(page, Math.min(size, 100), Sort.by("createdAt").descending());
        return ResponseEntity.ok(ApiResponse.ok(campaignService.listMembers(id, status, pageable, currentUser)));
    }

    @PostMapping("/{id}/members")
    @Operation(summary = "Add contacts or external recipients to campaign audience")
    public ResponseEntity<ApiResponse<List<CampaignMemberResponse>>> addMembers(
            @PathVariable Long id,
            @Valid @RequestBody AddCampaignMembersRequest request,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            HttpServletRequest httpRequest
    ) {
        List<CampaignMemberResponse> members = campaignService.addMembers(id, request, currentUser, extractClientIp(httpRequest));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Campaign audience updated", members));
    }

    @PatchMapping("/{id}/members/{memberId}/status")
    @Operation(summary = "Update engagement funnel status of a campaign member")
    public ResponseEntity<ApiResponse<CampaignMemberResponse>> updateMemberStatus(
            @PathVariable Long id,
            @PathVariable Long memberId,
            @Valid @RequestBody UpdateMemberStatusRequest request,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            HttpServletRequest httpRequest
    ) {
        CampaignMemberResponse updated = campaignService.updateMemberStatus(
                id, memberId, request, currentUser, extractClientIp(httpRequest)
        );
        return ResponseEntity.ok(ApiResponse.ok("Member engagement updated", updated));
    }

    @DeleteMapping("/{id}/members/{memberId}")
    @Operation(summary = "Remove a member from a campaign")
    public ResponseEntity<ApiResponse<Void>> removeMember(
            @PathVariable Long id,
            @PathVariable Long memberId,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            HttpServletRequest httpRequest
    ) {
        campaignService.removeMember(id, memberId, currentUser, extractClientIp(httpRequest));
        return ResponseEntity.ok(ApiResponse.okMessage("Campaign member removed"));
    }

    private String extractClientIp(HttpServletRequest request) {
        String xff = request.getHeader("X-Forwarded-For");
        if (xff != null && !xff.isBlank()) {
            return xff.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}