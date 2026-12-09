package com.crm.backend.modules.module09_activity_management.controller;

import com.crm.backend.common.dto.ApiResponse;
import com.crm.backend.common.dto.PagedResponse;
import com.crm.backend.modules.module09_activity_management.dto.ActivityCommentRequest;
import com.crm.backend.modules.module09_activity_management.dto.ActivityResponse;
import com.crm.backend.modules.module09_activity_management.dto.ActivitySummaryResponse;
import com.crm.backend.modules.module09_activity_management.dto.CreateActivityRequest;
import com.crm.backend.modules.module09_activity_management.dto.TimelineItemResponse;
import com.crm.backend.modules.module09_activity_management.dto.UpdateActivityRequest;
import com.crm.backend.modules.module09_activity_management.entity.ActivityType;
import com.crm.backend.modules.module09_activity_management.service.ActivityService;
import com.crm.backend.modules.module09_activity_management.service.TimelineService;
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

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/v1/activities")
@RequiredArgsConstructor
@Tag(name = "Activities", description = "Activity logging, comments, pinning, and unified CRM entity timelines")
public class ActivityController {

    private final ActivityService activityService;
    private final TimelineService timelineService;

    @PostMapping
    @Operation(summary = "Log a new CRM activity (call, email, note, etc.)")
    public ResponseEntity<ApiResponse<ActivityResponse>> createActivity(
            @Valid @RequestBody CreateActivityRequest request,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            HttpServletRequest httpRequest
    ) {
        ActivityResponse created = activityService.createActivity(request, currentUser, extractClientIp(httpRequest));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Activity logged successfully", created));
    }

    @GetMapping
    @Operation(summary = "List and filter activities within your hierarchy")
    public ResponseEntity<ApiResponse<PagedResponse<ActivityResponse>>> listActivities(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) ActivityType activityType,
            @RequestParam(required = false) Long contactId,
            @RequestParam(required = false) Long companyId,
            @RequestParam(required = false) Long leadId,
            @RequestParam(required = false) Long dealId,
            @RequestParam(defaultValue = "false") boolean pinnedOnly,
            @RequestParam(required = false) Instant fromDate,
            @RequestParam(required = false) Instant toDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "occurredAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir,
            @AuthenticationPrincipal CustomUserDetails currentUser
    ) {
        Sort sort = "asc".equalsIgnoreCase(sortDir)
                ? Sort.by(sortBy).ascending()
                : Sort.by(sortBy).descending();
        Pageable pageable = PageRequest.of(page, Math.min(size, 100), sort);

        return ResponseEntity.ok(ApiResponse.ok(
                activityService.listActivities(
                        search, activityType, contactId, companyId, leadId, dealId,
                        pinnedOnly, fromDate, toDate, pageable, currentUser
                )
        ));
    }

    @GetMapping("/summary")
    @Operation(summary = "Get activity breakdown counts")
    public ResponseEntity<ApiResponse<ActivitySummaryResponse>> getSummary(
            @AuthenticationPrincipal CustomUserDetails currentUser
    ) {
        return ResponseEntity.ok(ApiResponse.ok(activityService.getSummary(currentUser)));
    }

    @GetMapping("/timeline")
    @Operation(summary = "Get unified timeline combining activities, tasks, follow-ups, and meetings")
    public ResponseEntity<ApiResponse<List<TimelineItemResponse>>> getUnifiedTimeline(
            @RequestParam(required = false) Long contactId,
            @RequestParam(required = false) Long companyId,
            @RequestParam(required = false) Long leadId,
            @RequestParam(required = false) Long dealId,
            @RequestParam(defaultValue = "40") int limit,
            @AuthenticationPrincipal CustomUserDetails currentUser
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                timelineService.getUnifiedTimeline(contactId, companyId, leadId, dealId, limit, currentUser)
        ));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get an activity by ID including comments")
    public ResponseEntity<ApiResponse<ActivityResponse>> getActivityById(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails currentUser
    ) {
        return ResponseEntity.ok(ApiResponse.ok(activityService.getActivityById(id, currentUser)));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a logged activity")
    public ResponseEntity<ApiResponse<ActivityResponse>> updateActivity(
            @PathVariable Long id,
            @Valid @RequestBody UpdateActivityRequest request,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            HttpServletRequest httpRequest
    ) {
        ActivityResponse updated = activityService.updateActivity(id, request, currentUser, extractClientIp(httpRequest));
        return ResponseEntity.ok(ApiResponse.ok("Activity updated successfully", updated));
    }

    @PatchMapping("/{id}/pin")
    @Operation(summary = "Pin or unpin an activity")
    public ResponseEntity<ApiResponse<ActivityResponse>> togglePin(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            HttpServletRequest httpRequest
    ) {
        ActivityResponse updated = activityService.togglePin(id, currentUser, extractClientIp(httpRequest));
        return ResponseEntity.ok(ApiResponse.ok("Activity pin status updated", updated));
    }

    @PostMapping("/{id}/comments")
    @Operation(summary = "Add a comment to an activity")
    public ResponseEntity<ApiResponse<ActivityResponse>> addComment(
            @PathVariable Long id,
            @Valid @RequestBody ActivityCommentRequest request,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            HttpServletRequest httpRequest
    ) {
        ActivityResponse updated = activityService.addComment(id, request, currentUser, extractClientIp(httpRequest));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Comment added successfully", updated));
    }

    @DeleteMapping("/{id}/comments/{commentId}")
    @Operation(summary = "Delete a comment from an activity")
    public ResponseEntity<ApiResponse<ActivityResponse>> deleteComment(
            @PathVariable Long id,
            @PathVariable Long commentId,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            HttpServletRequest httpRequest
    ) {
        ActivityResponse updated = activityService.deleteComment(id, commentId, currentUser, extractClientIp(httpRequest));
        return ResponseEntity.ok(ApiResponse.ok("Comment deleted successfully", updated));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete an activity")
    public ResponseEntity<ApiResponse<Void>> deleteActivity(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            HttpServletRequest httpRequest
    ) {
        activityService.deleteActivity(id, currentUser, extractClientIp(httpRequest));
        return ResponseEntity.ok(ApiResponse.okMessage("Activity deleted successfully"));
    }

    private String extractClientIp(HttpServletRequest request) {
        String xff = request.getHeader("X-Forwarded-For");
        if (xff != null && !xff.isBlank()) {
            return xff.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}