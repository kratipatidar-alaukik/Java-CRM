package com.crm.backend.modules.module01_auth_user_management.controller;

import com.crm.backend.common.dto.ApiResponse;
import com.crm.backend.common.dto.PagedResponse;
import com.crm.backend.modules.module01_auth_user_management.dto.team.TeamMembersRequest;
import com.crm.backend.modules.module01_auth_user_management.dto.team.TeamRequest;
import com.crm.backend.modules.module01_auth_user_management.dto.team.TeamResponse;
import com.crm.backend.modules.module01_auth_user_management.service.TeamService;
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
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/teams")
@RequiredArgsConstructor
@Tag(name = "Teams", description = "Team creation, leadership assignment, and membership endpoints")
public class TeamController {

    private final TeamService teamService;

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    @Operation(summary = "Create a new team")
    public ResponseEntity<ApiResponse<TeamResponse>> createTeam(
            @Valid @RequestBody TeamRequest request,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            HttpServletRequest httpRequest
    ) {
        TeamResponse created = teamService.createTeam(request, currentUser, extractClientIp(httpRequest));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Team created successfully", created));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'TEAM_LEAD')")
    @Operation(summary = "List and filter teams")
    public ResponseEntity<ApiResponse<PagedResponse<TeamResponse>>> listTeams(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Boolean activeOnly,
            @RequestParam(required = false) Long adminId,
            @RequestParam(required = false) Long teamLeadId,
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
                teamService.listTeams(search, activeOnly, adminId, teamLeadId, pageable, currentUser)
        ));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a team by ID")
    public ResponseEntity<ApiResponse<TeamResponse>> getTeamById(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails currentUser
    ) {
        return ResponseEntity.ok(ApiResponse.ok(teamService.getTeamById(id, currentUser)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    @Operation(summary = "Update a team")
    public ResponseEntity<ApiResponse<TeamResponse>> updateTeam(
            @PathVariable Long id,
            @Valid @RequestBody TeamRequest request,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            HttpServletRequest httpRequest
    ) {
        TeamResponse updated = teamService.updateTeam(id, request, currentUser, extractClientIp(httpRequest));
        return ResponseEntity.ok(ApiResponse.ok("Team updated successfully", updated));
    }

    @PutMapping("/{id}/members")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'TEAM_LEAD')")
    @Operation(summary = "Assign users to a team")
    public ResponseEntity<ApiResponse<TeamResponse>> assignMembers(
            @PathVariable Long id,
            @Valid @RequestBody TeamMembersRequest request,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            HttpServletRequest httpRequest
    ) {
        TeamResponse updated = teamService.assignMembers(id, request, currentUser, extractClientIp(httpRequest));
        return ResponseEntity.ok(ApiResponse.ok("Team members assigned", updated));
    }

    @DeleteMapping("/{id}/members/{userId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'TEAM_LEAD')")
    @Operation(summary = "Remove a user from a team")
    public ResponseEntity<ApiResponse<TeamResponse>> removeMember(
            @PathVariable Long id,
            @PathVariable Long userId,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            HttpServletRequest httpRequest
    ) {
        TeamResponse updated = teamService.removeMember(id, userId, currentUser, extractClientIp(httpRequest));
        return ResponseEntity.ok(ApiResponse.ok("Team member removed", updated));
    }

    private String extractClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}