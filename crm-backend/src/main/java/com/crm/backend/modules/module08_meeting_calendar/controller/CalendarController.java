package com.crm.backend.modules.module08_meeting_calendar.controller;

import com.crm.backend.common.dto.ApiResponse;
import com.crm.backend.modules.module08_meeting_calendar.dto.CalendarEventResponse;
import com.crm.backend.modules.module08_meeting_calendar.service.CalendarService;
import com.crm.backend.security.principal.CustomUserDetails;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/v1/calendar")
@RequiredArgsConstructor
@Tag(name = "Calendar", description = "Unified calendar feed for meetings, tasks, and follow-ups")
public class CalendarController {

    private final CalendarService calendarService;

    @GetMapping("/events")
    @Operation(summary = "Get calendar events in a date range")
    public ResponseEntity<ApiResponse<List<CalendarEventResponse>>> getCalendarEvents(
            @RequestParam Instant from,
            @RequestParam Instant to,
            @RequestParam(defaultValue = "true") boolean includeTasks,
            @RequestParam(defaultValue = "true") boolean includeFollowUps,
            @AuthenticationPrincipal CustomUserDetails currentUser
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                calendarService.getCalendarEvents(from, to, includeTasks, includeFollowUps, currentUser)
        ));
    }
}