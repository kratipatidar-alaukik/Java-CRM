package com.crm.backend.modules.module04_contact_management.controller;

import com.crm.backend.common.dto.ApiResponse;
import com.crm.backend.common.dto.PagedResponse;
import com.crm.backend.modules.module04_contact_management.dto.ContactResponse;
import com.crm.backend.modules.module04_contact_management.dto.ContactSummaryResponse;
import com.crm.backend.modules.module04_contact_management.dto.CreateContactRequest;
import com.crm.backend.modules.module04_contact_management.dto.UpdateContactRequest;
import com.crm.backend.modules.module04_contact_management.service.ContactService;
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
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/contacts")
@RequiredArgsConstructor
@Tag(name = "Contacts", description = "Contact CRUD, search, archive/restore, and linked entity summaries")
public class ContactController {

    private final ContactService contactService;

    @PostMapping
    @Operation(summary = "Create a new contact")
    public ResponseEntity<ApiResponse<ContactResponse>> createContact(
            @Valid @RequestBody CreateContactRequest request,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            HttpServletRequest httpRequest
    ) {
        ContactResponse created = contactService.createContact(request, currentUser, extractClientIp(httpRequest));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Contact created successfully", created));
    }

    @GetMapping
    @Operation(summary = "List, search, and filter contacts within your hierarchy")
    public ResponseEntity<ApiResponse<PagedResponse<ContactResponse>>> listContacts(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Long companyId,
            @RequestParam(defaultValue = "false") Boolean isArchived,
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
                contactService.listContacts(search, companyId, isArchived, pageable, currentUser)
        ));
    }

    @GetMapping("/summary")
    @Operation(summary = "Lightweight active contact list for dropdowns")
    public ResponseEntity<ApiResponse<List<ContactSummaryResponse>>> listContactSummaries(
            @AuthenticationPrincipal CustomUserDetails currentUser
    ) {
        return ResponseEntity.ok(ApiResponse.ok(contactService.listContactSummaries(currentUser)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get contact details by ID")
    public ResponseEntity<ApiResponse<ContactResponse>> getContactById(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails currentUser
    ) {
        return ResponseEntity.ok(ApiResponse.ok(contactService.getContactById(id, currentUser)));
    }

    @GetMapping("/{id}/linked")
    @Operation(summary = "Get linked deals/tasks/meetings counts for a contact")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getLinkedEntities(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails currentUser
    ) {
        return ResponseEntity.ok(ApiResponse.ok(contactService.getLinkedEntities(id, currentUser)));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a contact")
    public ResponseEntity<ApiResponse<ContactResponse>> updateContact(
            @PathVariable Long id,
            @Valid @RequestBody UpdateContactRequest request,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            HttpServletRequest httpRequest
    ) {
        ContactResponse updated = contactService.updateContact(id, request, currentUser, extractClientIp(httpRequest));
        return ResponseEntity.ok(ApiResponse.ok("Contact updated successfully", updated));
    }

    @PatchMapping("/{id}/archive")
    @Operation(summary = "Archive a contact")
    public ResponseEntity<ApiResponse<ContactResponse>> archiveContact(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            HttpServletRequest httpRequest
    ) {
        ContactResponse archived = contactService.archiveContact(id, currentUser, extractClientIp(httpRequest));
        return ResponseEntity.ok(ApiResponse.ok("Contact archived", archived));
    }

    @PatchMapping("/{id}/restore")
    @Operation(summary = "Restore an archived contact")
    public ResponseEntity<ApiResponse<ContactResponse>> restoreContact(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            HttpServletRequest httpRequest
    ) {
        ContactResponse restored = contactService.restoreContact(id, currentUser, extractClientIp(httpRequest));
        return ResponseEntity.ok(ApiResponse.ok("Contact restored", restored));
    }

    private String extractClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}