package com.crm.backend.modules.module01_auth_user_management.controller;

import com.crm.backend.common.dto.ApiResponse;
import com.crm.backend.modules.module01_auth_user_management.dto.permission.PermissionResponse;
import com.crm.backend.modules.module01_auth_user_management.service.PermissionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/permissions")
@RequiredArgsConstructor
@Tag(name = "Permissions", description = "System permission catalog endpoints")
public class PermissionController {

    private final PermissionService permissionService;

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    @Operation(summary = "List all permissions, optionally filtered by module name")
    public ResponseEntity<ApiResponse<List<PermissionResponse>>> listPermissions(
            @RequestParam(required = false) String moduleName
    ) {
        return ResponseEntity.ok(ApiResponse.ok(permissionService.listPermissions(moduleName)));
    }
}