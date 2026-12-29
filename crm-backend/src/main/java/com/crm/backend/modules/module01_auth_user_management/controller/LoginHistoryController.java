package com.crm.backend.modules.module01_auth_user_management.controller;

import com.crm.backend.common.dto.ApiResponse;
import com.crm.backend.common.dto.PagedResponse;
import com.crm.backend.modules.module01_auth_user_management.dto.login_history.LoginHistoryResponse;
import com.crm.backend.modules.module01_auth_user_management.entity.LoginStatus;
import com.crm.backend.modules.module01_auth_user_management.entity.RoleName;
import com.crm.backend.modules.module01_auth_user_management.service.LoginHistoryService;
import com.crm.backend.security.principal.CustomUserDetails;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/login-history")
@RequiredArgsConstructor
@Tag(name = "Login History", description = "Authentication audit and login history endpoints")
public class LoginHistoryController {

    private final LoginHistoryService loginHistoryService;

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    @Operation(summary = "Search all login history records (Super Admin & Admin)")
    public ResponseEntity<ApiResponse<PagedResponse<LoginHistoryResponse>>> searchLoginHistory(
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) LoginStatus status,
            @RequestParam(required = false) String email,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "loggedInAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir,
            @AuthenticationPrincipal CustomUserDetails currentUser
    ) {
        Sort sort = "asc".equalsIgnoreCase(sortDir)
                ? Sort.by(sortBy).ascending()
                : Sort.by(sortBy).descending();
        Pageable pageable = PageRequest.of(page, Math.min(size, 100), sort);
        boolean excludeSuperAdmin = currentUser == null || currentUser.getRoleName() != RoleName.SUPER_ADMIN;

        return ResponseEntity.ok(ApiResponse.ok(
                loginHistoryService.searchLoginHistory(userId, status, email, excludeSuperAdmin, pageable)
        ));
    }

    @GetMapping("/me")
    @Operation(summary = "View your own login history")
    public ResponseEntity<ApiResponse<PagedResponse<LoginHistoryResponse>>> getMyLoginHistory(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal CustomUserDetails currentUser
    ) {
        Pageable pageable = PageRequest.of(page, Math.min(size, 100));
        return ResponseEntity.ok(ApiResponse.ok(
                loginHistoryService.getMyLoginHistory(currentUser.getId(), pageable)
        ));
    }
}