package com.crm.backend.modules.module14_quotation_invoice.controller;

import com.crm.backend.common.dto.ApiResponse;
import com.crm.backend.common.dto.PagedResponse;
import com.crm.backend.modules.module10_communication_webhooks.dto.CommunicationMessageResponse;
import com.crm.backend.modules.module14_quotation_invoice.dto.SendDocumentEmailRequest;
import com.crm.backend.modules.module14_quotation_invoice.dto.invoice.CreateInvoiceRequest;
import com.crm.backend.modules.module14_quotation_invoice.dto.invoice.InvoicePaymentRequest;
import com.crm.backend.modules.module14_quotation_invoice.dto.invoice.InvoiceResponse;
import com.crm.backend.modules.module14_quotation_invoice.entity.InvoiceStatus;
import com.crm.backend.modules.module14_quotation_invoice.service.BillingEmailService;
import com.crm.backend.modules.module14_quotation_invoice.service.InvoicePdfService;
import com.crm.backend.modules.module14_quotation_invoice.service.InvoiceService;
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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/invoices")
@RequiredArgsConstructor
@Tag(name = "Invoices", description = "Invoice lifecycle and payment tracking endpoints")
public class InvoiceController {

    private final InvoiceService invoiceService;
    private final InvoicePdfService invoicePdfService;
    private final BillingEmailService billingEmailService;

    @PostMapping
    @Operation(summary = "Create an invoice (from quotationId or manual items)")
    public ResponseEntity<ApiResponse<InvoiceResponse>> createInvoice(
            @Valid @RequestBody CreateInvoiceRequest request,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            HttpServletRequest httpRequest
    ) {
        InvoiceResponse created = invoiceService.createInvoice(
                request, currentUser, extractClientIp(httpRequest)
        );
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Invoice created successfully", created));
    }

    @GetMapping
    @Operation(summary = "Search and filter invoices")
    public ResponseEntity<ApiResponse<PagedResponse<InvoiceResponse>>> listInvoices(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) InvoiceStatus status,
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
                invoiceService.listInvoices(search, status, companyId, dealId, pageable)
        ));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get invoice with line items by ID")
    public ResponseEntity<ApiResponse<InvoiceResponse>> getInvoiceById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(invoiceService.getInvoiceById(id)));
    }

    @PatchMapping("/{id}/issue")
    @Operation(summary = "Issue a DRAFT invoice")
    public ResponseEntity<ApiResponse<InvoiceResponse>> issueInvoice(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            HttpServletRequest httpRequest
    ) {
        InvoiceResponse issued = invoiceService.issueInvoice(id, currentUser, extractClientIp(httpRequest));
        return ResponseEntity.ok(ApiResponse.ok("Invoice issued successfully", issued));
    }

    @PostMapping("/{id}/payments")
    @Operation(summary = "Record a partial or full payment on an invoice")
    public ResponseEntity<ApiResponse<InvoiceResponse>> recordPayment(
            @PathVariable Long id,
            @Valid @RequestBody InvoicePaymentRequest request,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            HttpServletRequest httpRequest
    ) {
        InvoiceResponse updated = invoiceService.recordPayment(
                id, request, currentUser, extractClientIp(httpRequest)
        );
        return ResponseEntity.ok(ApiResponse.ok("Payment recorded successfully", updated));
    }

    @PatchMapping("/{id}/cancel")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    @Operation(summary = "Cancel an unpaid invoice")
    public ResponseEntity<ApiResponse<InvoiceResponse>> cancelInvoice(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            HttpServletRequest httpRequest
    ) {
        InvoiceResponse cancelled = invoiceService.cancelInvoice(id, currentUser, extractClientIp(httpRequest));
        return ResponseEntity.ok(ApiResponse.ok("Invoice cancelled", cancelled));
    }

    @GetMapping(value = "/{id}/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    @Operation(summary = "Download branded invoice PDF")
    public ResponseEntity<byte[]> downloadInvoicePdf(@PathVariable Long id) {
        InvoiceResponse invoice = invoiceService.getInvoiceById(id);
        byte[] pdfBytes = invoicePdfService.generateInvoicePdf(id);
        String safeFile = invoice.getInvoiceNumber() != null
                ? invoice.getInvoiceNumber().replaceAll("[^A-Za-z0-9._-]", "_")
                : "invoice-" + id;
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + safeFile + ".pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdfBytes);
    }

    @PostMapping("/{id}/send-email")
    @Operation(summary = "Email invoice with PDF attachment via SMTP")
    public ResponseEntity<ApiResponse<CommunicationMessageResponse>> sendInvoiceEmail(
            @PathVariable Long id,
            @Valid @RequestBody SendDocumentEmailRequest request,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            HttpServletRequest httpRequest
    ) {
        CommunicationMessageResponse sent = billingEmailService.emailInvoice(
                id, request, currentUser, extractClientIp(httpRequest)
        );
        return ResponseEntity.ok(ApiResponse.ok("Invoice email dispatched", sent));
    }

    private String extractClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}