package com.crm.backend.modules.module02_dashboard.controller;

import com.crm.backend.common.dto.ApiResponse;
import com.crm.backend.modules.module02_dashboard.dto.GlobalSearchResultResponse;
import com.crm.backend.modules.module02_dashboard.service.GlobalSearchService;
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

import java.util.List;

@RestController
@RequestMapping("/api/v1/search")
@RequiredArgsConstructor
@Tag(name = "Global Search", description = "Role-scoped global CRM search across modules")
public class GlobalSearchController {

    private final GlobalSearchService globalSearchService;

    @GetMapping
    @Operation(summary = "Search CRM records across leads, contacts, companies, deals, tasks, tickets, invoices, and quotations")
    public ResponseEntity<ApiResponse<List<GlobalSearchResultResponse>>> search(
            @RequestParam(defaultValue = "") String q,
            @RequestParam(defaultValue = "20") int limit,
            @AuthenticationPrincipal CustomUserDetails currentUser
    ) {
        return ResponseEntity.ok(ApiResponse.ok(globalSearchService.search(q, limit, currentUser)));
    }
}
