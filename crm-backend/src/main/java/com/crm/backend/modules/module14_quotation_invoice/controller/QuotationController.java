package com.crm.backend.modules.module14_quotation_invoice.controller;

import com.crm.backend.common.dto.ApiResponse;
import com.crm.backend.common.dto.PagedResponse;
import com.crm.backend.modules.module10_communication_webhooks.dto.CommunicationMessageResponse;
import com.crm.backend.modules.module14_quotation_invoice.dto.SendDocumentEmailRequest;
import com.crm.backend.modules.module14_quotation_invoice.dto.invoice.InvoiceResponse;
import com.crm.backend.modules.module14_quotation_invoice.dto.quotation.CreateQuotationRequest;
import com.crm.backend.modules.module14_quotation_invoice.dto.quotation.QuotationResponse;
import com.crm.backend.modules.module14_quotation_invoice.entity.QuotationStatus;
import com.crm.backend.modules.module14_quotation_invoice.service.BillingEmailService;
import com.crm.backend.modules.module14_quotation_invoice.service.QuotationPdfService;
import com.crm.backend.modules.module14_quotation_invoice.service.QuotationService;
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

import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/quotations")
@RequiredArgsConstructor
@Tag(name = "Quotations", description = "Commercial quotation management and invoice conversion endpoints")
public class QuotationController {

    private final QuotationService quotationService;
    private final QuotationPdfService quotationPdfService;
    private final BillingEmailService billingEmailService;

    @PostMapping
    @Operation(summary = "Create a new quotation")
    public ResponseEntity<ApiResponse<QuotationResponse>> createQuotation(
            @Valid @RequestBody CreateQuotationRequest request,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            HttpServletRequest httpRequest
    ) {
        QuotationResponse created = quotationService.createQuotation(
                request, currentUser, extractClientIp(httpRequest)
        );
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Quotation created successfully", created));
    }

    @GetMapping
    @Operation(summary = "Search and filter quotations")
    public ResponseEntity<ApiResponse<PagedResponse<QuotationResponse>>> listQuotations(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) QuotationStatus status,
            @RequestParam(required = false) Long companyId,
            @RequestParam(required = false) Long dealId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir
    ) {
        Sort sort = "asc".equalsIgnoreCase(sortDir)
                ? Sort.by(sortBy).ascending()
                : Sort.by(sortBy).descending();
        Pageable pageable = PageRequest.of(page, Math.min(size, 100), sort);

        return ResponseEntity.ok(ApiResponse.ok(
                quotationService.listQuotations(search, status, companyId, dealId, pageable)
        ));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get quotation with line items by ID")
    public ResponseEntity<ApiResponse<QuotationResponse>> getQuotationById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(quotationService.getQuotationById(id)));
    }

    @GetMapping(value = "/{id}/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    @Operation(summary = "Download branded quotation PDF")
    public ResponseEntity<byte[]> downloadQuotationPdf(@PathVariable Long id) {
        QuotationResponse quotation = quotationService.getQuotationById(id);
        byte[] pdfBytes = quotationPdfService.generateQuotationPdf(id);
        String safeFile = quotation.getQuotationNumber() != null
                ? quotation.getQuotationNumber().replaceAll("[^A-Za-z0-9._-]", "_")
                : "quotation-" + id;
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + safeFile + ".pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdfBytes);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a DRAFT quotation")
    public ResponseEntity<ApiResponse<QuotationResponse>> updateQuotation(
            @PathVariable Long id,
            @Valid @RequestBody CreateQuotationRequest request,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            HttpServletRequest httpRequest
    ) {
        QuotationResponse updated = quotationService.updateQuotation(
                id, request, currentUser, extractClientIp(httpRequest)
        );
        return ResponseEntity.ok(ApiResponse.ok("Quotation updated successfully", updated));
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Transition quotation status (SENT, ACCEPTED, REJECTED, EXPIRED)")
    public ResponseEntity<ApiResponse<QuotationResponse>> updateStatus(
            @PathVariable Long id,
            @RequestParam QuotationStatus status,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            HttpServletRequest httpRequest
    ) {
        QuotationResponse updated = quotationService.updateStatus(
                id, status, currentUser, extractClientIp(httpRequest)
        );
        return ResponseEntity.ok(ApiResponse.ok("Quotation status updated", updated));
    }

    @PostMapping("/{id}/convert-to-invoice")
    @Operation(summary = "Convert an ACCEPTED quotation into an issued Invoice")
    public ResponseEntity<ApiResponse<InvoiceResponse>> convertToInvoice(
            @PathVariable Long id,
            @RequestParam(required = false) LocalDate dueDate,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            HttpServletRequest httpRequest
    ) {
        InvoiceResponse invoice = quotationService.convertToInvoice(
                id, dueDate, currentUser, extractClientIp(httpRequest)
        );
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Quotation converted to invoice", invoice));
    }

    @PostMapping("/{id}/send-email")
    @Operation(summary = "Email quotation with PDF attachment via SMTP")
    public ResponseEntity<ApiResponse<CommunicationMessageResponse>> sendQuotationEmail(
            @PathVariable Long id,
            @Valid @RequestBody SendDocumentEmailRequest request,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            HttpServletRequest httpRequest
    ) {
        CommunicationMessageResponse sent = billingEmailService.emailQuotation(
                id, request, currentUser, extractClientIp(httpRequest)
        );
        return ResponseEntity.ok(ApiResponse.ok("Quotation email dispatched", sent));
    }

    private String extractClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}