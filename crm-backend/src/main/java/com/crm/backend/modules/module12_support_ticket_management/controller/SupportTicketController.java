package com.crm.backend.modules.module12_support_ticket_management.controller;

import com.crm.backend.common.dto.ApiResponse;
import com.crm.backend.common.dto.PagedResponse;
import com.crm.backend.modules.module12_support_ticket_management.dto.CreateTicketRequest;
import com.crm.backend.modules.module12_support_ticket_management.dto.TicketAssignRequest;
import com.crm.backend.modules.module12_support_ticket_management.dto.TicketCommentRequest;
import com.crm.backend.modules.module12_support_ticket_management.dto.TicketResponse;
import com.crm.backend.modules.module12_support_ticket_management.dto.TicketStatusUpdateRequest;
import com.crm.backend.modules.module12_support_ticket_management.dto.TicketSummaryResponse;
import com.crm.backend.modules.module12_support_ticket_management.dto.UpdateTicketRequest;
import com.crm.backend.modules.module12_support_ticket_management.entity.TicketCategory;
import com.crm.backend.modules.module12_support_ticket_management.entity.TicketPriority;
import com.crm.backend.modules.module12_support_ticket_management.entity.TicketStatus;
import com.crm.backend.modules.module12_support_ticket_management.service.SupportTicketService;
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

@RestController
@RequestMapping("/api/v1/tickets")
@RequiredArgsConstructor
@Tag(name = "Support Tickets", description = "Customer support ticket queue, SLA monitoring, assignment, and comments")
public class SupportTicketController {

    private final SupportTicketService ticketService;

    @PostMapping
    @Operation(summary = "Create a new support ticket")
    public ResponseEntity<ApiResponse<TicketResponse>> createTicket(
            @Valid @RequestBody CreateTicketRequest request,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            HttpServletRequest httpRequest
    ) {
        TicketResponse created = ticketService.createTicket(request, currentUser, extractClientIp(httpRequest));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Support ticket created successfully", created));
    }

    @GetMapping
    @Operation(summary = "List and filter support tickets within your hierarchy")
    public ResponseEntity<ApiResponse<PagedResponse<TicketResponse>>> listTickets(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) TicketStatus status,
            @RequestParam(required = false) TicketPriority priority,
            @RequestParam(required = false) TicketCategory category,
            @RequestParam(required = false) Long contactId,
            @RequestParam(defaultValue = "false") boolean slaBreachedOnly,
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
                ticketService.listTickets(
                        search, status, priority, category, contactId, slaBreachedOnly, pageable, currentUser
                )
        ));
    }

    @GetMapping("/summary")
    @Operation(summary = "Get support queue summary KPIs")
    public ResponseEntity<ApiResponse<TicketSummaryResponse>> getSummary(
            @AuthenticationPrincipal CustomUserDetails currentUser
    ) {
        return ResponseEntity.ok(ApiResponse.ok(ticketService.getSummary(currentUser)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get support ticket details and comment thread")
    public ResponseEntity<ApiResponse<TicketResponse>> getTicketById(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails currentUser
    ) {
        return ResponseEntity.ok(ApiResponse.ok(ticketService.getTicketById(id, currentUser)));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a support ticket")
    public ResponseEntity<ApiResponse<TicketResponse>> updateTicket(
            @PathVariable Long id,
            @Valid @RequestBody UpdateTicketRequest request,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            HttpServletRequest httpRequest
    ) {
        TicketResponse updated = ticketService.updateTicket(id, request, currentUser, extractClientIp(httpRequest));
        return ResponseEntity.ok(ApiResponse.ok("Support ticket updated successfully", updated));
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Transition ticket status and record resolution notes")
    public ResponseEntity<ApiResponse<TicketResponse>> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody TicketStatusUpdateRequest request,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            HttpServletRequest httpRequest
    ) {
        TicketResponse updated = ticketService.updateStatus(id, request, currentUser, extractClientIp(httpRequest));
        return ResponseEntity.ok(ApiResponse.ok("Ticket status updated", updated));
    }

    @PatchMapping("/{id}/assign")
    @Operation(summary = "Assign a support ticket to an agent")
    public ResponseEntity<ApiResponse<TicketResponse>> assignTicket(
            @PathVariable Long id,
            @Valid @RequestBody TicketAssignRequest request,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            HttpServletRequest httpRequest
    ) {
        TicketResponse updated = ticketService.assignTicket(id, request, currentUser, extractClientIp(httpRequest));
        return ResponseEntity.ok(ApiResponse.ok("Ticket assigned", updated));
    }

    @PostMapping("/{id}/comments")
    @Operation(summary = "Add a public reply or internal note to a ticket")
    public ResponseEntity<ApiResponse<TicketResponse>> addComment(
            @PathVariable Long id,
            @Valid @RequestBody TicketCommentRequest request,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            HttpServletRequest httpRequest
    ) {
        TicketResponse updated = ticketService.addComment(id, request, currentUser, extractClientIp(httpRequest));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Comment added successfully", updated));
    }

    @DeleteMapping("/{id}/comments/{commentId}")
    @Operation(summary = "Delete a comment from a ticket")
    public ResponseEntity<ApiResponse<TicketResponse>> deleteComment(
            @PathVariable Long id,
            @PathVariable Long commentId,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            HttpServletRequest httpRequest
    ) {
        TicketResponse updated = ticketService.deleteComment(id, commentId, currentUser, extractClientIp(httpRequest));
        return ResponseEntity.ok(ApiResponse.ok("Comment deleted successfully", updated));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a support ticket")
    public ResponseEntity<ApiResponse<Void>> deleteTicket(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            HttpServletRequest httpRequest
    ) {
        ticketService.deleteTicket(id, currentUser, extractClientIp(httpRequest));
        return ResponseEntity.ok(ApiResponse.okMessage("Support ticket deleted successfully"));
    }

    private String extractClientIp(HttpServletRequest request) {
        String xff = request.getHeader("X-Forwarded-For");
        if (xff != null && !xff.isBlank()) {
            return xff.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}