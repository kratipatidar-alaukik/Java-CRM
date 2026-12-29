package com.crm.backend.modules.module01_auth_user_management.controller;

import com.crm.backend.common.dto.ApiResponse;
import com.crm.backend.modules.module01_auth_user_management.dto.role.RoleResponse;
import com.crm.backend.modules.module01_auth_user_management.dto.role.UpdateRolePermissionsRequest;
import com.crm.backend.modules.module01_auth_user_management.service.RoleService;
import com.crm.backend.security.principal.CustomUserDetails;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/roles")
@RequiredArgsConstructor
@Tag(name = "Roles", description = "Role hierarchy and permission assignment endpoints")
public class RoleController {

    private final RoleService roleService;

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'TEAM_LEAD')")
    @Operation(summary = "List all roles with their assigned permissions")
    public ResponseEntity<ApiResponse<List<RoleResponse>>> listRoles(
            @AuthenticationPrincipal CustomUserDetails currentUser
    ) {
        return ResponseEntity.ok(ApiResponse.ok(roleService.listRoles(currentUser)));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'TEAM_LEAD')")
    @Operation(summary = "Get a role and its permissions by ID")
    public ResponseEntity<ApiResponse<RoleResponse>> getRoleById(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails currentUser
    ) {
        return ResponseEntity.ok(ApiResponse.ok(roleService.getRoleById(id, currentUser)));
    }

    @PutMapping("/{id}/permissions")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @Operation(summary = "Update permissions assigned to a role (Super Admin only)")
    public ResponseEntity<ApiResponse<RoleResponse>> updateRolePermissions(
            @PathVariable Long id,
            @Valid @RequestBody UpdateRolePermissionsRequest request,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            HttpServletRequest httpRequest
    ) {
        RoleResponse updated = roleService.updateRolePermissions(
                id, request, currentUser, extractClientIp(httpRequest)
        );
        return ResponseEntity.ok(ApiResponse.ok("Role permissions updated", updated));
    }

    private String extractClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}