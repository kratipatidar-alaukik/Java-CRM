package com.crm.backend.modules.module03_lead_management.controller;

import com.crm.backend.common.dto.ApiResponse;
import com.crm.backend.common.dto.PagedResponse;
import com.crm.backend.modules.module03_lead_management.dto.CreateLeadRequest;
import com.crm.backend.modules.module03_lead_management.dto.LeadAssignRequest;
import com.crm.backend.modules.module03_lead_management.dto.LeadAssignmentHistoryResponse;
import com.crm.backend.modules.module03_lead_management.dto.LeadConvertRequest;
import com.crm.backend.modules.module03_lead_management.dto.LeadImportResponse;
import com.crm.backend.modules.module03_lead_management.dto.LeadResponse;
import com.crm.backend.modules.module03_lead_management.dto.LeadStatusUpdateRequest;
import com.crm.backend.modules.module03_lead_management.dto.UpdateLeadRequest;
import com.crm.backend.modules.module03_lead_management.entity.LeadPriority;
import com.crm.backend.modules.module03_lead_management.entity.LeadStatus;
import com.crm.backend.modules.module03_lead_management.service.LeadAssignmentService;
import com.crm.backend.modules.module03_lead_management.service.LeadConversionService;
import com.crm.backend.modules.module03_lead_management.service.LeadImportExportService;
import com.crm.backend.modules.module03_lead_management.service.LeadService;
import com.crm.backend.security.principal.CustomUserDetails;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/v1/leads")
@RequiredArgsConstructor
@Tag(name = "Leads", description = "Lead management, assignment, conversion, and CSV import/export endpoints")
public class LeadController {

    private final LeadService leadService;
    private final LeadAssignmentService leadAssignmentService;
    private final LeadConversionService leadConversionService;
    private final LeadImportExportService leadImportExportService;

    @PostMapping
    @Operation(summary = "Create a new lead")
    public ResponseEntity<ApiResponse<LeadResponse>> createLead(
            @Valid @RequestBody CreateLeadRequest request,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            HttpServletRequest httpRequest
    ) {
        LeadResponse created = leadService.createLead(request, currentUser, extractClientIp(httpRequest));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Lead created successfully", created));
    }

    @GetMapping
    @Operation(summary = "Search and filter leads")
    public ResponseEntity<ApiResponse<PagedResponse<LeadResponse>>> listLeads(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) LeadStatus status,
            @RequestParam(required = false) LeadPriority priority,
            @RequestParam(required = false) Long sourceId,
            @RequestParam(required = false) Long assignedToId,
            @RequestParam(required = false) Boolean archived,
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
                leadService.listLeads(search, status, priority, sourceId, assignedToId, archived, pageable, currentUser)
        ));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a lead by ID")
    public ResponseEntity<ApiResponse<LeadResponse>> getLeadById(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails currentUser
    ) {
        return ResponseEntity.ok(ApiResponse.ok(leadService.getLeadById(id, currentUser)));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update lead details")
    public ResponseEntity<ApiResponse<LeadResponse>> updateLead(
            @PathVariable Long id,
            @Valid @RequestBody UpdateLeadRequest request,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            HttpServletRequest httpRequest
    ) {
        LeadResponse updated = leadService.updateLead(id, request, currentUser, extractClientIp(httpRequest));
        return ResponseEntity.ok(ApiResponse.ok("Lead updated successfully", updated));
    }

    @PatchMapping("/{id}/assign")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'TEAM_LEAD')")
    @Operation(summary = "Assign or reassign a lead to a user")
    public ResponseEntity<ApiResponse<LeadResponse>> assignLead(
            @PathVariable Long id,
            @Valid @RequestBody LeadAssignRequest request,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            HttpServletRequest httpRequest
    ) {
        LeadResponse updated = leadAssignmentService.assignLead(id, request, currentUser, extractClientIp(httpRequest));
        return ResponseEntity.ok(ApiResponse.ok("Lead assigned successfully", updated));
    }

    @GetMapping("/{id}/assignment-history")
    @Operation(summary = "Get assignment history for a lead")
    public ResponseEntity<ApiResponse<List<LeadAssignmentHistoryResponse>>> getAssignmentHistory(
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(ApiResponse.ok(leadAssignmentService.getAssignmentHistory(id)));
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Update lead status")
    public ResponseEntity<ApiResponse<LeadResponse>> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody LeadStatusUpdateRequest request,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            HttpServletRequest httpRequest
    ) {
        LeadResponse updated = leadService.updateStatus(
                id, request.getStatus(), currentUser, extractClientIp(httpRequest)
        );
        return ResponseEntity.ok(ApiResponse.ok("Lead status updated", updated));
    }

    @PatchMapping("/{id}/archive")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'TEAM_LEAD')")
    @Operation(summary = "Archive or restore a lead")
    public ResponseEntity<ApiResponse<LeadResponse>> archiveLead(
            @PathVariable Long id,
            @RequestParam(defaultValue = "true") boolean archive,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            HttpServletRequest httpRequest
    ) {
        LeadResponse updated = leadService.archiveLead(id, archive, currentUser, extractClientIp(httpRequest));
        String msg = archive ? "Lead archived successfully" : "Lead restored successfully";
        return ResponseEntity.ok(ApiResponse.ok(msg, updated));
    }

    @PostMapping("/{id}/convert")
    @Operation(summary = "Convert a lead into a Company record")
    public ResponseEntity<ApiResponse<LeadResponse>> convertLead(
            @PathVariable Long id,
            @Valid @RequestBody LeadConvertRequest request,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            HttpServletRequest httpRequest
    ) {
        LeadResponse converted = leadConversionService.convertLead(
                id, request, currentUser, extractClientIp(httpRequest)
        );
        return ResponseEntity.ok(ApiResponse.ok("Lead converted successfully", converted));
    }

    @PostMapping(value = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'TEAM_LEAD')")
    @Operation(summary = "Import leads from a CSV file")
    public ResponseEntity<ApiResponse<LeadImportResponse>> importCsv(
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            HttpServletRequest httpRequest
    ) {
        LeadImportResponse report = leadImportExportService.importCsv(
                file, currentUser, extractClientIp(httpRequest)
        );
        return ResponseEntity.ok(ApiResponse.ok("CSV import completed", report));
    }

    @GetMapping("/export")
    @Operation(summary = "Export leads to CSV")
    public ResponseEntity<byte[]> exportCsv(
            @RequestParam(required = false) LeadStatus status,
            @RequestParam(required = false) Long assignedToId,
            @RequestParam(required = false) Boolean archived,
            @AuthenticationPrincipal CustomUserDetails currentUser
    ) {
        byte[] csvBytes = leadImportExportService.exportCsv(status, assignedToId, archived, currentUser);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"leads.csv\"")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(csvBytes);
    }

    private String extractClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}