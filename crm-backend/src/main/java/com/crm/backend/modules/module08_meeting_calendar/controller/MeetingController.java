package com.crm.backend.modules.module08_meeting_calendar.controller;

import com.crm.backend.common.dto.ApiResponse;
import com.crm.backend.common.dto.PagedResponse;
import com.crm.backend.modules.module08_meeting_calendar.dto.CreateMeetingRequest;
import com.crm.backend.modules.module08_meeting_calendar.dto.MeetingResponse;
import com.crm.backend.modules.module08_meeting_calendar.dto.MeetingStatusUpdateRequest;
import com.crm.backend.modules.module08_meeting_calendar.dto.MeetingSummaryResponse;
import com.crm.backend.modules.module08_meeting_calendar.dto.ParticipantRsvpRequest;
import com.crm.backend.modules.module08_meeting_calendar.dto.UpdateMeetingRequest;
import com.crm.backend.modules.module08_meeting_calendar.entity.MeetingStatus;
import com.crm.backend.modules.module08_meeting_calendar.entity.MeetingType;
import com.crm.backend.modules.module08_meeting_calendar.service.MeetingService;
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
@RequestMapping("/api/v1/meetings")
@RequiredArgsConstructor
@Tag(name = "Meetings", description = "Meeting scheduling, participants, RSVP, and conflict checking")
public class MeetingController {

    private final MeetingService meetingService;

    @PostMapping
    @Operation(summary = "Schedule a new meeting")
    public ResponseEntity<ApiResponse<MeetingResponse>> createMeeting(
            @Valid @RequestBody CreateMeetingRequest request,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            HttpServletRequest httpRequest
    ) {
        MeetingResponse created = meetingService.createMeeting(request, currentUser, extractClientIp(httpRequest));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Meeting scheduled successfully", created));
    }

    private static final java.util.Set<String> ALLOWED_SORT_FIELDS = java.util.Set.of(
            "startTime", "endTime", "createdAt", "updatedAt", "title", "status", "meetingType"
    );

    @GetMapping
    @Operation(summary = "List and filter meetings within your hierarchy")
    public ResponseEntity<ApiResponse<PagedResponse<MeetingResponse>>> listMeetings(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) MeetingStatus status,
            @RequestParam(required = false) MeetingType meetingType,
            @RequestParam(required = false) Long contactId,
            @RequestParam(required = false) Long leadId,
            @RequestParam(required = false) Long dealId,
            @RequestParam(required = false) Instant fromDate,
            @RequestParam(required = false) Instant toDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "startTime") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir,
            @AuthenticationPrincipal CustomUserDetails currentUser
    ) {
        String safeSortBy = ALLOWED_SORT_FIELDS.contains(sortBy) ? sortBy : "startTime";
        Sort sort = "asc".equalsIgnoreCase(sortDir)
                ? Sort.by(safeSortBy).ascending()
                : Sort.by(safeSortBy).descending();
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 100), sort);

        return ResponseEntity.ok(ApiResponse.ok(
                meetingService.listMeetings(
                        search, status, meetingType, contactId, leadId, dealId,
                        fromDate, toDate, pageable, currentUser
                )
        ));
    }

    @GetMapping("/summary")
    @Operation(summary = "Get meeting summary KPIs")
    public ResponseEntity<ApiResponse<MeetingSummaryResponse>> getSummary(
            @RequestParam(required = false) Integer tzOffsetMinutes,
            @AuthenticationPrincipal CustomUserDetails currentUser
    ) {
        return ResponseEntity.ok(ApiResponse.ok(meetingService.getSummary(currentUser, tzOffsetMinutes)));
    }

    @GetMapping("/conflicts")
    @Operation(summary = "Check overlapping meetings for an organizer in a time slot")
    public ResponseEntity<ApiResponse<List<MeetingResponse>>> checkConflicts(
            @RequestParam Instant startTime,
            @RequestParam Instant endTime,
            @RequestParam(required = false) Long organizerId,
            @RequestParam(required = false) Long excludeMeetingId,
            @AuthenticationPrincipal CustomUserDetails currentUser
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                meetingService.checkConflicts(startTime, endTime, organizerId, excludeMeetingId, currentUser)
        ));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get meeting details by ID")
    public ResponseEntity<ApiResponse<MeetingResponse>> getMeetingById(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails currentUser
    ) {
        return ResponseEntity.ok(ApiResponse.ok(meetingService.getMeetingById(id, currentUser)));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a meeting")
    public ResponseEntity<ApiResponse<MeetingResponse>> updateMeeting(
            @PathVariable Long id,
            @Valid @RequestBody UpdateMeetingRequest request,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            HttpServletRequest httpRequest
    ) {
        MeetingResponse updated = meetingService.updateMeeting(id, request, currentUser, extractClientIp(httpRequest));
        return ResponseEntity.ok(ApiResponse.ok("Meeting updated successfully", updated));
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Update meeting status and outcome notes")
    public ResponseEntity<ApiResponse<MeetingResponse>> updateMeetingStatus(
            @PathVariable Long id,
            @Valid @RequestBody MeetingStatusUpdateRequest request,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            HttpServletRequest httpRequest
    ) {
        MeetingResponse updated = meetingService.updateMeetingStatus(id, request, currentUser, extractClientIp(httpRequest));
        return ResponseEntity.ok(ApiResponse.ok("Meeting status updated", updated));
    }

    @PatchMapping("/{id}/participants/{participantId}/rsvp")
    @Operation(summary = "Update a participant's RSVP status")
    public ResponseEntity<ApiResponse<MeetingResponse>> updateParticipantRsvp(
            @PathVariable Long id,
            @PathVariable Long participantId,
            @Valid @RequestBody ParticipantRsvpRequest request,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            HttpServletRequest httpRequest
    ) {
        MeetingResponse updated = meetingService.updateParticipantRsvp(
                id, participantId, request, currentUser, extractClientIp(httpRequest)
        );
        return ResponseEntity.ok(ApiResponse.ok("RSVP updated", updated));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a meeting")
    public ResponseEntity<ApiResponse<Void>> deleteMeeting(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            HttpServletRequest httpRequest
    ) {
        meetingService.deleteMeeting(id, currentUser, extractClientIp(httpRequest));
        return ResponseEntity.ok(ApiResponse.okMessage("Meeting deleted successfully"));
    }

    private String extractClientIp(HttpServletRequest request) {
        String xff = request.getHeader("X-Forwarded-For");
        if (xff != null && !xff.isBlank()) {
            return xff.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}