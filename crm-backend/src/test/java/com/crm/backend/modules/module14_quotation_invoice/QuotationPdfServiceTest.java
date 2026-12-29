package com.crm.backend.modules.module14_quotation_invoice;

import com.crm.backend.common.exception.CrmException;
import com.crm.backend.modules.module01_auth_user_management.entity.User;
import com.crm.backend.modules.module05_company_management.entity.Company;
import com.crm.backend.modules.module14_quotation_invoice.entity.Quotation;
import com.crm.backend.modules.module14_quotation_invoice.entity.QuotationItem;
import com.crm.backend.modules.module14_quotation_invoice.entity.QuotationStatus;
import com.crm.backend.modules.module14_quotation_invoice.mapper.QuotationMapper;
import com.crm.backend.modules.module14_quotation_invoice.repository.QuotationRepository;
import com.crm.backend.modules.module14_quotation_invoice.service.QuotationPdfService;
import com.crm.backend.modules.module17_settings_audit_security.entity.CompanySettings;
import com.crm.backend.modules.module17_settings_audit_security.repository.CompanySettingsRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class QuotationPdfServiceTest {

    @Mock
    private QuotationRepository quotationRepository;
    @Mock
    private CompanySettingsRepository companySettingsRepository;

    private QuotationPdfService pdfService;

    @BeforeEach
    void setUp() {
        pdfService = new QuotationPdfService(quotationRepository, new QuotationMapper(), companySettingsRepository);
    }

    @Test
    void generateQuotationPdf_producesValidPdfDocument() {
        Company company = new Company();
        company.setId(5L);
        company.setName("Acme Corp");

        User creator = new User();
        creator.setId(1L);
        creator.setFirstName("Riya");
        creator.setLastName("Kapoor");

        Quotation quotation = new Quotation();
        quotation.setId(42L);
        quotation.setQuotationNumber("QT-2026-0042");
        quotation.setCompany(company);
        quotation.setCreatedBy(creator);
        quotation.setStatus(QuotationStatus.SENT);
        quotation.setSubtotal(new BigDecimal("1000.00"));
        quotation.setDiscountAmount(new BigDecimal("50.00"));
        quotation.setTaxAmount(new BigDecimal("171.00"));
        quotation.setTotalAmount(new BigDecimal("1121.00"));
        quotation.setValidUntil(LocalDate.of(2026, 12, 31));
        quotation.setNotes("Net 15 days payment terms.");
        quotation.setCreatedAt(Instant.now());

        QuotationItem item = new QuotationItem();
        item.setId(100L);
        item.setItemName("Enterprise CRM License");
        item.setDescription("Annual seat subscription");
        item.setQuantity(10);
        item.setUnitPrice(new BigDecimal("100.00"));
        item.setDiscountAmount(new BigDecimal("50.00"));
        item.setTaxRate(new BigDecimal("18.00"));
        item.setLineTotal(new BigDecimal("1121.00"));
        quotation.addItem(item);

        CompanySettings settings = new CompanySettings();
        settings.setCompanyName("CRM Enterprise Global Inc");
        settings.setSupportEmail("sales@crm.com");
        settings.setDefaultCurrency("INR");

        when(quotationRepository.findByIdWithDetails(42L)).thenReturn(Optional.of(quotation));
        when(companySettingsRepository.findFirstWithDetails()).thenReturn(Optional.of(settings));

        byte[] pdf = pdfService.generateQuotationPdf(42L);

        assertTrue(pdf.length > 500);
        String header = new String(pdf, 0, 5, StandardCharsets.US_ASCII);
        assertEquals("%PDF-", header);
    }

    @Test
    void generateQuotationPdf_throwsNotFoundForMissingQuotation() {
        when(quotationRepository.findByIdWithDetails(999L)).thenReturn(Optional.empty());
        CrmException ex = assertThrows(CrmException.class, () -> pdfService.generateQuotationPdf(999L));
        assertEquals(404, ex.getStatus().value());
    }
}
