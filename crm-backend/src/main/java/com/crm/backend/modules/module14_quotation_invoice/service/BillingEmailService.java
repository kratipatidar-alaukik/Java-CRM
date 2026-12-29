package com.crm.backend.modules.module14_quotation_invoice.service;

import com.crm.backend.common.exception.CrmException;
import com.crm.backend.modules.module04_contact_management.entity.Contact;
import com.crm.backend.modules.module04_contact_management.repository.ContactRepository;
import com.crm.backend.modules.module10_communication_webhooks.dto.CommunicationMessageResponse;
import com.crm.backend.modules.module10_communication_webhooks.entity.DeliveryStatus;
import com.crm.backend.modules.module10_communication_webhooks.service.CommunicationService;
import com.crm.backend.modules.module14_quotation_invoice.dto.SendDocumentEmailRequest;
import com.crm.backend.modules.module14_quotation_invoice.entity.Invoice;
import com.crm.backend.modules.module14_quotation_invoice.entity.Quotation;
import com.crm.backend.modules.module14_quotation_invoice.entity.QuotationStatus;
import com.crm.backend.modules.module14_quotation_invoice.repository.InvoiceRepository;
import com.crm.backend.modules.module14_quotation_invoice.repository.QuotationRepository;
import com.crm.backend.modules.module17_settings_audit_security.entity.CompanySettings;
import com.crm.backend.modules.module17_settings_audit_security.repository.CompanySettingsRepository;
import com.crm.backend.security.principal.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

/**
 * Emails Quotations and Invoices with their generated PDF attachments via Module 10 SMTP gateway.
 */
@Service
@RequiredArgsConstructor
public class BillingEmailService {

    private final QuotationRepository quotationRepository;
    private final InvoiceRepository invoiceRepository;
    private final QuotationPdfService quotationPdfService;
    private final InvoicePdfService invoicePdfService;
    private final ContactRepository contactRepository;
    private final CompanySettingsRepository companySettingsRepository;
    private final CommunicationService communicationService;

    @Transactional
    public CommunicationMessageResponse emailQuotation(
            Long quotationId,
            SendDocumentEmailRequest request,
            CustomUserDetails actor,
            String ipAddress
    ) {
        Quotation quotation = quotationRepository.findByIdWithDetails(quotationId)
                .orElseThrow(() -> CrmException.notFound("Quotation not found with id: " + quotationId));

        byte[] pdfBytes = quotationPdfService.generateQuotationPdf(quotationId);
        Contact contact = quotation.getContactId() != null
                ? contactRepository.findByIdWithDetails(quotation.getContactId()).orElse(null)
                : null;
        CompanySettings settings = companySettingsRepository.findFirstWithDetails().orElse(null);

        String brand = companyTitle(settings);
        String currency = currencyCode(settings);
        String docNum = quotation.getQuotationNumber();
        String subject = isNotBlank(request.getSubject())
                ? request.getSubject().trim()
                : "Quotation " + docNum + " from " + brand;
        String customNote = isNotBlank(request.getMessage()) ? request.getMessage().trim() + "\n\n" : "";

        String body = """
                Hello,

                %sPlease find attached quotation %s from %s.

                Summary:
                - Quotation Number: %s
                - Total Amount: %s
                - Valid Until: %s

                Let us know if you have any questions.

                Best regards,
                %s
                """.formatted(
                customNote,
                docNum,
                brand,
                docNum,
                BillingPdfSupport.formatMoney(quotation.getTotalAmount(), currency),
                quotation.getValidUntil() != null ? quotation.getValidUntil().toString() : "Upon acceptance",
                brand
        ).trim();

        String safeFile = docNum != null ? docNum.replaceAll("[^A-Za-z0-9._-]", "_") : "quotation-" + quotationId;
        CommunicationMessageResponse response = communicationService.sendEmailWithAttachment(
                request.getRecipientEmail(),
                subject,
                body,
                contact,
                null,
                quotation.getDeal(),
                safeFile + ".pdf",
                pdfBytes,
                "application/pdf",
                actor,
                ipAddress
        );

        if (response.getStatus() != DeliveryStatus.FAILED && quotation.getStatus() == QuotationStatus.DRAFT) {
            quotation.setStatus(QuotationStatus.SENT);
            quotationRepository.save(quotation);
        }
        return response;
    }

    @Transactional
    public CommunicationMessageResponse emailInvoice(
            Long invoiceId,
            SendDocumentEmailRequest request,
            CustomUserDetails actor,
            String ipAddress
    ) {
        Invoice invoice = invoiceRepository.findByIdWithDetails(invoiceId)
                .orElseThrow(() -> CrmException.notFound("Invoice not found with id: " + invoiceId));

        byte[] pdfBytes = invoicePdfService.generateInvoicePdf(invoiceId);
        Contact contact = invoice.getContactId() != null
                ? contactRepository.findByIdWithDetails(invoice.getContactId()).orElse(null)
                : null;
        CompanySettings settings = companySettingsRepository.findFirstWithDetails().orElse(null);

        String brand = companyTitle(settings);
        String currency = currencyCode(settings);
        String docNum = invoice.getInvoiceNumber();
        String subject = isNotBlank(request.getSubject())
                ? request.getSubject().trim()
                : "Invoice " + docNum + " from " + brand;
        String customNote = isNotBlank(request.getMessage()) ? request.getMessage().trim() + "\n\n" : "";

        String body = """
                Hello,

                %sPlease find attached invoice %s from %s.

                Summary:
                - Invoice Number: %s
                - Total Amount: %s
                - Balance Due: %s
                - Due Date: %s

                Thank you for your business.

                Best regards,
                %s
                """.formatted(
                customNote,
                docNum,
                brand,
                docNum,
                BillingPdfSupport.formatMoney(invoice.getTotalAmount(), currency),
                BillingPdfSupport.formatMoney(invoice.getAmountDue(), currency),
                invoice.getDueDate() != null ? invoice.getDueDate().toString() : "Upon receipt",
                brand
        ).trim();

        String safeFile = docNum != null ? docNum.replaceAll("[^A-Za-z0-9._-]", "_") : "invoice-" + invoiceId;
        return communicationService.sendEmailWithAttachment(
                request.getRecipientEmail(),
                subject,
                body,
                contact,
                null,
                invoice.getDeal(),
                safeFile + ".pdf",
                pdfBytes,
                "application/pdf",
                actor,
                ipAddress
        );
    }

    private String companyTitle(CompanySettings settings) {
        return settings != null && isNotBlank(settings.getCompanyName())
                ? settings.getCompanyName().trim()
                : "Enterprise CRM";
    }

    private String currencyCode(CompanySettings settings) {
        return settings != null && isNotBlank(settings.getDefaultCurrency())
                ? settings.getDefaultCurrency().toUpperCase(Locale.ROOT)
                : "USD";
    }

    private boolean isNotBlank(String value) {
        return value != null && !value.isBlank();
    }
}
