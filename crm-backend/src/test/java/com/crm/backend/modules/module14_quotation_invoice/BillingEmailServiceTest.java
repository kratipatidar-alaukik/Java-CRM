package com.crm.backend.modules.module14_quotation_invoice;

import com.crm.backend.modules.module01_auth_user_management.entity.Role;
import com.crm.backend.modules.module01_auth_user_management.entity.RoleName;
import com.crm.backend.modules.module01_auth_user_management.entity.User;
import com.crm.backend.modules.module04_contact_management.entity.Contact;
import com.crm.backend.modules.module04_contact_management.repository.ContactRepository;
import com.crm.backend.modules.module10_communication_webhooks.dto.CommunicationMessageResponse;
import com.crm.backend.modules.module10_communication_webhooks.entity.DeliveryStatus;
import com.crm.backend.modules.module10_communication_webhooks.service.CommunicationService;
import com.crm.backend.modules.module14_quotation_invoice.dto.SendDocumentEmailRequest;
import com.crm.backend.modules.module14_quotation_invoice.entity.Invoice;
import com.crm.backend.modules.module14_quotation_invoice.entity.InvoiceStatus;
import com.crm.backend.modules.module14_quotation_invoice.entity.Quotation;
import com.crm.backend.modules.module14_quotation_invoice.entity.QuotationStatus;
import com.crm.backend.modules.module14_quotation_invoice.repository.InvoiceRepository;
import com.crm.backend.modules.module14_quotation_invoice.repository.QuotationRepository;
import com.crm.backend.modules.module14_quotation_invoice.service.BillingEmailService;
import com.crm.backend.modules.module14_quotation_invoice.service.InvoicePdfService;
import com.crm.backend.modules.module14_quotation_invoice.service.QuotationPdfService;
import com.crm.backend.modules.module17_settings_audit_security.entity.CompanySettings;
import com.crm.backend.modules.module17_settings_audit_security.repository.CompanySettingsRepository;
import com.crm.backend.security.principal.CustomUserDetails;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BillingEmailServiceTest {

    @Mock private QuotationRepository quotationRepository;
    @Mock private InvoiceRepository invoiceRepository;
    @Mock private QuotationPdfService quotationPdfService;
    @Mock private InvoicePdfService invoicePdfService;
    @Mock private ContactRepository contactRepository;
    @Mock private CompanySettingsRepository companySettingsRepository;
    @Mock private CommunicationService communicationService;

    private BillingEmailService billingEmailService;
    private CustomUserDetails actor;

    @BeforeEach
    void setUp() {
        billingEmailService = new BillingEmailService(
                quotationRepository,
                invoiceRepository,
                quotationPdfService,
                invoicePdfService,
                contactRepository,
                companySettingsRepository,
                communicationService
        );

        Role role = new Role();
        role.setName(RoleName.ADMIN);
        role.setHierarchyLevel(3);
        User user = new User();
        user.setId(2L);
        user.setFirstName("Admin");
        user.setLastName("User");
        user.setEmail("admin@crm.com");
        user.setPasswordHash("x");
        user.setRole(role);
        user.setIsActive(true);
        user.setTokenVersion(0);
        actor = CustomUserDetails.from(user);
    }

    @Test
    void emailQuotationAttachesPdfAndMarksDraftAsSent() {
        Quotation quotation = new Quotation();
        quotation.setId(10L);
        quotation.setQuotationNumber("QT-1001");
        quotation.setStatus(QuotationStatus.DRAFT);
        quotation.setTotalAmount(new BigDecimal("1250.00"));
        quotation.setContactId(8L);

        Contact contact = new Contact();
        contact.setId(8L);
        contact.setEmail("client@acme.com");

        CompanySettings settings = new CompanySettings();
        settings.setCompanyName("Acme Cloud");
        settings.setDefaultCurrency("USD");

        byte[] fakePdf = "%PDF-1.4 quotation".getBytes();
        when(quotationRepository.findByIdWithDetails(10L)).thenReturn(Optional.of(quotation));
        when(quotationPdfService.generateQuotationPdf(10L)).thenReturn(fakePdf);
        when(contactRepository.findByIdWithDetails(8L)).thenReturn(Optional.of(contact));
        when(companySettingsRepository.findFirstWithDetails()).thenReturn(Optional.of(settings));
        when(communicationService.sendEmailWithAttachment(
                eq("client@acme.com"), anyString(), anyString(), eq(contact), isNull(), isNull(),
                eq("QT-1001.pdf"), eq(fakePdf), eq("application/pdf"), eq(actor), eq("127.0.0.1")
        )).thenReturn(CommunicationMessageResponse.builder().status(DeliveryStatus.SENT).build());

        SendDocumentEmailRequest req = new SendDocumentEmailRequest();
        req.setRecipientEmail("client@acme.com");

        CommunicationMessageResponse res = billingEmailService.emailQuotation(10L, req, actor, "127.0.0.1");

        assertEquals(DeliveryStatus.SENT, res.getStatus());
        assertEquals(QuotationStatus.SENT, quotation.getStatus());
        verify(quotationRepository).save(quotation);
    }

    @Test
    void emailInvoiceAttachesPdfViaCommunicationService() {
        Invoice invoice = new Invoice();
        invoice.setId(20L);
        invoice.setInvoiceNumber("INV-2001");
        invoice.setStatus(InvoiceStatus.ISSUED);
        invoice.setTotalAmount(new BigDecimal("900.00"));
        invoice.setAmountDue(new BigDecimal("900.00"));

        byte[] fakePdf = "%PDF-1.4 invoice".getBytes();
        when(invoiceRepository.findByIdWithDetails(20L)).thenReturn(Optional.of(invoice));
        when(invoicePdfService.generateInvoicePdf(20L)).thenReturn(fakePdf);
        when(companySettingsRepository.findFirstWithDetails()).thenReturn(Optional.empty());
        when(communicationService.sendEmailWithAttachment(
                eq("billing@acme.com"), anyString(), anyString(), isNull(), isNull(), isNull(),
                eq("INV-2001.pdf"), eq(fakePdf), eq("application/pdf"), eq(actor), eq("127.0.0.1")
        )).thenReturn(CommunicationMessageResponse.builder().status(DeliveryStatus.SENT).build());

        SendDocumentEmailRequest req = new SendDocumentEmailRequest();
        req.setRecipientEmail("billing@acme.com");

        CommunicationMessageResponse res = billingEmailService.emailInvoice(20L, req, actor, "127.0.0.1");

        assertEquals(DeliveryStatus.SENT, res.getStatus());
        verify(invoicePdfService).generateInvoicePdf(20L);
    }
}
