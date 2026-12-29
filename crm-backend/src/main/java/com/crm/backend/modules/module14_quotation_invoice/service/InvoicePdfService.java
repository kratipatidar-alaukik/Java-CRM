package com.crm.backend.modules.module14_quotation_invoice.service;

import com.crm.backend.common.exception.CrmException;
import com.crm.backend.modules.module14_quotation_invoice.dto.invoice.InvoiceResponse;
import com.crm.backend.modules.module14_quotation_invoice.entity.Invoice;
import com.crm.backend.modules.module14_quotation_invoice.mapper.InvoiceMapper;
import com.crm.backend.modules.module14_quotation_invoice.repository.InvoiceRepository;
import com.crm.backend.modules.module17_settings_audit_security.entity.CompanySettings;
import com.crm.backend.modules.module17_settings_audit_security.repository.CompanySettingsRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Generates branded A4 PDF documents for commercial invoices (Module 14).
 */
@Service
@RequiredArgsConstructor
public class InvoicePdfService {

    private final InvoiceRepository invoiceRepository;
    private final InvoiceMapper invoiceMapper;
    private final CompanySettingsRepository companySettingsRepository;

    @Transactional(readOnly = true)
    public byte[] generateInvoicePdf(Long invoiceId) {
        Invoice entity = invoiceRepository.findByIdWithDetails(invoiceId)
                .orElseThrow(() -> CrmException.notFound("Invoice not found with id: " + invoiceId));
        InvoiceResponse inv = invoiceMapper.toResponse(entity, true);
        CompanySettings settings = companySettingsRepository.findFirstWithDetails().orElse(null);

        BillingPdfSupport.PdfSpec spec = new BillingPdfSupport.PdfSpec(
                "INVOICE",
                inv.getInvoiceNumber(),
                inv.getCompanyName(),
                inv.getDealName(),
                inv.getCreatedByName(),
                "INVOICE DETAILS",
                List.of(
                        "Status: " + inv.getStatus().name(),
                        "Issue Date: " + (inv.getIssueDate() != null ? inv.getIssueDate().toString() : "-"),
                        "Due Date: " + (inv.getDueDate() != null ? inv.getDueDate().toString() : "Upon receipt")
                ),
                inv.getItems(),
                inv.getSubtotal(),
                inv.getDiscountAmount(),
                inv.getTaxAmount(),
                inv.getTotalAmount(),
                inv.getAmountPaid(),
                inv.getAmountDue(),
                inv.getNotes()
        );
        return BillingPdfSupport.render(spec, settings);
    }
}
