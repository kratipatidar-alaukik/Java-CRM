package com.crm.backend.modules.module14_quotation_invoice.service;

import com.crm.backend.common.exception.CrmException;
import com.crm.backend.modules.module14_quotation_invoice.dto.quotation.QuotationResponse;
import com.crm.backend.modules.module14_quotation_invoice.entity.Quotation;
import com.crm.backend.modules.module14_quotation_invoice.mapper.QuotationMapper;
import com.crm.backend.modules.module14_quotation_invoice.repository.QuotationRepository;
import com.crm.backend.modules.module17_settings_audit_security.entity.CompanySettings;
import com.crm.backend.modules.module17_settings_audit_security.repository.CompanySettingsRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Generates branded A4 PDF documents for commercial quotations (Module 14).
 */
@Service
@RequiredArgsConstructor
public class QuotationPdfService {

    private static final DateTimeFormatter DATE_FMT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd").withZone(ZoneOffset.UTC);

    private final QuotationRepository quotationRepository;
    private final QuotationMapper quotationMapper;
    private final CompanySettingsRepository companySettingsRepository;

    @Transactional(readOnly = true)
    public byte[] generateQuotationPdf(Long quotationId) {
        Quotation entity = quotationRepository.findByIdWithDetails(quotationId)
                .orElseThrow(() -> CrmException.notFound("Quotation not found with id: " + quotationId));
        QuotationResponse q = quotationMapper.toResponse(entity, true);
        CompanySettings settings = companySettingsRepository.findFirstWithDetails().orElse(null);

        BillingPdfSupport.PdfSpec spec = new BillingPdfSupport.PdfSpec(
                "QUOTATION",
                q.getQuotationNumber(),
                q.getCompanyName(),
                q.getDealName(),
                q.getCreatedByName(),
                "QUOTATION DETAILS",
                List.of(
                        "Status: " + q.getStatus().name(),
                        "Created: " + (q.getCreatedAt() != null ? DATE_FMT.format(q.getCreatedAt()) : "-"),
                        "Valid Until: " + (q.getValidUntil() != null ? q.getValidUntil().toString() : "Upon acceptance")
                ),
                q.getItems(),
                q.getSubtotal(),
                q.getDiscountAmount(),
                q.getTaxAmount(),
                q.getTotalAmount(),
                null,
                null,
                q.getNotes()
        );
        return BillingPdfSupport.render(spec, settings);
    }
}
