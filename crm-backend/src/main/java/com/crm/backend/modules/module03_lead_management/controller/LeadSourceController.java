package com.crm.backend.modules.module03_lead_management.controller;

import com.crm.backend.common.dto.ApiResponse;
import com.crm.backend.modules.module03_lead_management.dto.LeadSourceRequest;
import com.crm.backend.modules.module03_lead_management.dto.LeadSourceResponse;
import com.crm.backend.modules.module03_lead_management.service.LeadSourceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/lead-sources")
@RequiredArgsConstructor
@Tag(name = "Lead Sources", description = "Lead acquisition source management endpoints")
public class LeadSourceController {

    private final LeadSourceService leadSourceService;

    @GetMapping
    @Operation(summary = "List lead sources")
    public ResponseEntity<ApiResponse<List<LeadSourceResponse>>> listSources(
            @RequestParam(defaultValue = "true") boolean activeOnly
    ) {
        return ResponseEntity.ok(ApiResponse.ok(leadSourceService.listSources(activeOnly)));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    @Operation(summary = "Create a new lead source")
    public ResponseEntity<ApiResponse<LeadSourceResponse>> createSource(
            @Valid @RequestBody LeadSourceRequest request
    ) {
        LeadSourceResponse created = leadSourceService.createSource(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Lead source created", created));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    @Operation(summary = "Update a lead source")
    public ResponseEntity<ApiResponse<LeadSourceResponse>> updateSource(
            @PathVariable Long id,
            @Valid @RequestBody LeadSourceRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Lead source updated", leadSourceService.updateSource(id, request)));
    }
}