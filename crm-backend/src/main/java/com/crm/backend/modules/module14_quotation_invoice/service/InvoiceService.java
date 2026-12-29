package com.crm.backend.modules.module14_quotation_invoice.service;

import com.crm.backend.common.dto.PagedResponse;
import com.crm.backend.common.exception.CrmException;
import com.crm.backend.modules.module01_auth_user_management.entity.User;
import com.crm.backend.modules.module01_auth_user_management.repository.UserRepository;
import com.crm.backend.modules.module01_auth_user_management.service.AuditLogService;
import com.crm.backend.modules.module05_company_management.entity.Company;
import com.crm.backend.modules.module05_company_management.repository.CompanyRepository;
import com.crm.backend.modules.module06_deal_pipeline.entity.Deal;
import com.crm.backend.modules.module06_deal_pipeline.repository.DealRepository;
import com.crm.backend.modules.module14_quotation_invoice.dto.invoice.CreateInvoiceRequest;
import com.crm.backend.modules.module14_quotation_invoice.dto.invoice.InvoicePaymentRequest;
import com.crm.backend.modules.module14_quotation_invoice.dto.invoice.InvoiceResponse;
import com.crm.backend.modules.module14_quotation_invoice.dto.quotation.LineItemRequest;
import com.crm.backend.modules.module14_quotation_invoice.entity.Invoice;
import com.crm.backend.modules.module14_quotation_invoice.entity.InvoiceItem;
import com.crm.backend.modules.module14_quotation_invoice.entity.InvoiceStatus;
import com.crm.backend.modules.module14_quotation_invoice.entity.Quotation;
import com.crm.backend.modules.module14_quotation_invoice.entity.QuotationItem;
import com.crm.backend.modules.module14_quotation_invoice.entity.QuotationStatus;
import com.crm.backend.modules.module14_quotation_invoice.mapper.InvoiceMapper;
import com.crm.backend.modules.module14_quotation_invoice.repository.InvoiceRepository;
import com.crm.backend.modules.module14_quotation_invoice.repository.QuotationRepository;
import com.crm.backend.modules.module15_notification_management.entity.NotificationType;
import com.crm.backend.modules.module15_notification_management.event.CrmNotificationEvent;
import com.crm.backend.modules.module19_workflow_automation.entity.WorkflowTriggerType;
import com.crm.backend.modules.module19_workflow_automation.service.WorkflowEngineService;
import com.crm.backend.security.principal.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class InvoiceService {

    private final InvoiceRepository invoiceRepository;
    private final QuotationRepository quotationRepository;
    private final CompanyRepository companyRepository;
    private final DealRepository dealRepository;
    private final UserRepository userRepository;
    private final BillingCalculationService billingService;
    private final InvoiceMapper invoiceMapper;
    private final AuditLogService auditLogService;
    private final ApplicationEventPublisher eventPublisher;
    private final WorkflowEngineService workflowEngineService;

    @Transactional
    public InvoiceResponse createInvoice(
            CreateInvoiceRequest request,
            CustomUserDetails actor,
            String ipAddress
    ) {
        User actorUser = userRepository.findById(actor.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));

        if (request.getQuotationId() != null) {
            Quotation quotation = quotationRepository.findByIdWithDetails(request.getQuotationId())
                    .orElseThrow(() -> CrmException.notFound("Quotation not found with id: " + request.getQuotationId()));
            if (quotation.getStatus() != QuotationStatus.ACCEPTED) {
                throw CrmException.badRequest("Only ACCEPTED quotations can be converted to an invoice");
            }
            return createFromQuotation(quotation, request.getDueDate(), actorUser, ipAddress);
        }

        if (request.getItems() == null || request.getItems().isEmpty()) {
            throw CrmException.badRequest("Either quotationId or at least one line item is required");
        }

        Company company = request.getCompanyId() != null
                ? companyRepository.findById(request.getCompanyId())
                        .orElseThrow(() -> CrmException.notFound("Company not found with id: " + request.getCompanyId()))
                : null;

        Deal deal = request.getDealId() != null
                ? dealRepository.findById(request.getDealId())
                        .orElseThrow(() -> CrmException.notFound("Deal not found with id: " + request.getDealId()))
                : null;

        Invoice invoice = new Invoice();
        invoice.setInvoiceNumber(generateInvoiceNumber());
        invoice.setCompany(company);
        invoice.setContactId(request.getContactId());
        invoice.setDeal(deal);
        invoice.setCreatedBy(actorUser);
        invoice.setStatus(InvoiceStatus.DRAFT);
        invoice.setIssueDate(request.getIssueDate());
        invoice.setDueDate(request.getDueDate());
        invoice.setNotes(request.getNotes() != null ? request.getNotes().trim() : null);

        List<BillingCalculationService.LineCalculation> calcs = new ArrayList<>();
        for (LineItemRequest itemReq : request.getItems()) {
            BillingCalculationService.LineCalculation calc = billingService.calculateLine(itemReq);
            calcs.add(calc);

            InvoiceItem item = new InvoiceItem();
            item.setProductId(itemReq.getProductId());
            item.setItemName(itemReq.getItemName().trim());
            item.setDescription(itemReq.getDescription() != null ? itemReq.getDescription().trim() : null);
            item.setQuantity(itemReq.getQuantity());
            item.setUnitPrice(billingService.scale(itemReq.getUnitPrice()));
            item.setTaxRate(billingService.scale(itemReq.getTaxRate()));
            item.setDiscountAmount(calc.getDiscount());
            item.setLineTotal(calc.getLineTotal());
            invoice.addItem(item);
        }

        BillingCalculationService.DocumentTotals totals = billingService.calculateTotals(calcs);
        invoice.setSubtotal(totals.getSubtotal());
        invoice.setDiscountAmount(totals.getDiscountAmount());
        invoice.setTaxAmount(totals.getTaxAmount());
        invoice.setTotalAmount(totals.getTotalAmount());
        invoice.setAmountPaid(billingService.scale(BigDecimal.ZERO));
        invoice.setAmountDue(totals.getTotalAmount());

        Invoice saved = invoiceRepository.save(invoice);

        auditLogService.log(
                actorUser,
                "INVOICE_CREATED",
                "Invoice",
                saved.getId(),
                "{\"number\":\"" + saved.getInvoiceNumber() + "\",\"total\":" + saved.getTotalAmount() + "}",
                ipAddress
        );

        return invoiceMapper.toResponse(saved, true);
    }

    @Transactional
    public InvoiceResponse createFromQuotation(
            Quotation quotation,
            LocalDate dueDate,
            User actorUser,
            String ipAddress
    ) {
        Invoice invoice = new Invoice();
        invoice.setInvoiceNumber(generateInvoiceNumber());
        invoice.setQuotation(quotation);
        invoice.setCompany(quotation.getCompany());
        invoice.setContactId(quotation.getContactId());
        invoice.setDeal(quotation.getDeal());
        invoice.setCreatedBy(actorUser);
        invoice.setStatus(InvoiceStatus.ISSUED);
        invoice.setIssueDate(LocalDate.now());
        invoice.setDueDate(dueDate != null ? dueDate : LocalDate.now().plusDays(15));
        invoice.setSubtotal(quotation.getSubtotal());
        invoice.setDiscountAmount(quotation.getDiscountAmount());
        invoice.setTaxAmount(quotation.getTaxAmount());
        invoice.setTotalAmount(quotation.getTotalAmount());
        invoice.setAmountPaid(billingService.scale(BigDecimal.ZERO));
        invoice.setAmountDue(quotation.getTotalAmount());
        invoice.setNotes(quotation.getNotes());

        for (QuotationItem qItem : quotation.getItems()) {
            InvoiceItem item = new InvoiceItem();
            item.setProductId(qItem.getProductId());
            item.setItemName(qItem.getItemName());
            item.setDescription(qItem.getDescription());
            item.setQuantity(qItem.getQuantity());
            item.setUnitPrice(qItem.getUnitPrice());
            item.setTaxRate(qItem.getTaxRate());
            item.setDiscountAmount(qItem.getDiscountAmount());
            item.setLineTotal(qItem.getLineTotal());
            invoice.addItem(item);
        }

        Invoice saved = invoiceRepository.save(invoice);

        notifyInvoiceStakeholders(
                saved,
                actorUser,
                "Invoice Issued",
                "Invoice " + saved.getInvoiceNumber() + " was created and issued",
                NotificationType.INVOICE_ISSUED
        );

        auditLogService.log(
                actorUser,
                "INVOICE_CREATED_FROM_QUOTATION",
                "Invoice",
                saved.getId(),
                "{\"number\":\"" + saved.getInvoiceNumber() + "\",\"quotationId\":" + quotation.getId() + "}",
                ipAddress
        );

        return invoiceMapper.toResponse(saved, true);
    }

    @Transactional(readOnly = true)
    public PagedResponse<InvoiceResponse> listInvoices(
            String search,
            InvoiceStatus status,
            Long companyId,
            Long dealId,
            Pageable pageable
    ) {
        String normalizedSearch = (search == null || search.isBlank()) ? null : search.trim();
        Page<InvoiceResponse> page = invoiceRepository
                .searchInvoices(normalizedSearch, status, companyId, dealId, pageable)
                .map(inv -> invoiceMapper.toResponse(inv, false));
        return PagedResponse.from(page);
    }

    @Transactional(readOnly = true)
    public InvoiceResponse getInvoiceById(Long id) {
        Invoice invoice = invoiceRepository.findByIdWithDetails(id)
                .orElseThrow(() -> CrmException.notFound("Invoice not found with id: " + id));
        return invoiceMapper.toResponse(invoice, true);
    }

    @Transactional
    public InvoiceResponse issueInvoice(Long id, CustomUserDetails actor, String ipAddress) {
        Invoice invoice = invoiceRepository.findByIdWithDetails(id)
                .orElseThrow(() -> CrmException.notFound("Invoice not found with id: " + id));

        if (invoice.getStatus() != InvoiceStatus.DRAFT) {
            throw CrmException.badRequest("Only DRAFT invoices can be issued");
        }

        User actorUser = userRepository.findById(actor.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));

        invoice.setStatus(InvoiceStatus.ISSUED);
        if (invoice.getIssueDate() == null) {
            invoice.setIssueDate(LocalDate.now());
        }
        if (invoice.getDueDate() == null) {
            invoice.setDueDate(LocalDate.now().plusDays(15));
        }

        Invoice saved = invoiceRepository.save(invoice);

        notifyInvoiceStakeholders(
                saved,
                actorUser,
                "Invoice Issued",
                "Invoice " + saved.getInvoiceNumber() + " was created and issued",
                NotificationType.INVOICE_ISSUED
        );

        auditLogService.log(
                actorUser,
                "INVOICE_ISSUED",
                "Invoice",
                saved.getId(),
                "{\"number\":\"" + saved.getInvoiceNumber() + "\"}",
                ipAddress
        );

        return invoiceMapper.toResponse(saved, true);
    }

    @Transactional
    public InvoiceResponse recordPayment(
            Long id,
            InvoicePaymentRequest request,
            CustomUserDetails actor,
            String ipAddress
    ) {
        Invoice invoice = invoiceRepository.findByIdWithDetails(id)
                .orElseThrow(() -> CrmException.notFound("Invoice not found with id: " + id));

        if (invoice.getStatus() != InvoiceStatus.ISSUED
                && invoice.getStatus() != InvoiceStatus.PARTIALLY_PAID
                && invoice.getStatus() != InvoiceStatus.OVERDUE) {
            throw CrmException.badRequest("Payments can only be recorded on ISSUED, PARTIALLY_PAID, or OVERDUE invoices");
        }

        BigDecimal payment = billingService.scale(request.getPaymentAmount());
        if (payment.compareTo(invoice.getAmountDue()) > 0) {
            throw CrmException.badRequest("Payment amount exceeds remaining amount due (" + invoice.getAmountDue() + ")");
        }

        User actorUser = userRepository.findById(actor.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));

        BigDecimal newPaid = billingService.scale(invoice.getAmountPaid().add(payment));
        BigDecimal newDue = billingService.scale(invoice.getTotalAmount().subtract(newPaid));

        invoice.setAmountPaid(newPaid);
        invoice.setAmountDue(newDue);

        if (newDue.compareTo(BigDecimal.ZERO) == 0) {
            invoice.setStatus(InvoiceStatus.PAID);
            invoice.setPaidAt(Instant.now());
        } else {
            invoice.setStatus(InvoiceStatus.PARTIALLY_PAID);
        }

        Invoice saved = invoiceRepository.save(invoice);

        if (saved.getStatus() == InvoiceStatus.PAID) {
            notifyInvoiceStakeholders(
                    saved,
                    actorUser,
                    "Invoice Paid",
                    "Invoice " + saved.getInvoiceNumber() + " has been paid in full",
                    NotificationType.INVOICE_PAID
            );
        }

        auditLogService.log(
                actorUser,
                "INVOICE_PAYMENT_RECORDED",
                "Invoice",
                saved.getId(),
                "{\"payment\":" + payment + ",\"amountDue\":" + newDue + "}",
                ipAddress
        );

        return invoiceMapper.toResponse(saved, true);
    }

    @Transactional
    public InvoiceResponse cancelInvoice(Long id, CustomUserDetails actor, String ipAddress) {
        Invoice invoice = invoiceRepository.findByIdWithDetails(id)
                .orElseThrow(() -> CrmException.notFound("Invoice not found with id: " + id));

        if (invoice.getStatus() == InvoiceStatus.PAID) {
            throw CrmException.badRequest("Paid invoices cannot be cancelled");
        }

        User actorUser = userRepository.findById(actor.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));

        invoice.setStatus(InvoiceStatus.CANCELLED);
        Invoice saved = invoiceRepository.save(invoice);

        auditLogService.log(
                actorUser,
                "INVOICE_CANCELLED",
                "Invoice",
                saved.getId(),
                "{\"number\":\"" + saved.getInvoiceNumber() + "\"}",
                ipAddress
        );

        return invoiceMapper.toResponse(saved, true);
    }

    @Transactional
    public int markOverdueInvoices() {
        List<Invoice> overdue = invoiceRepository.findOverdueInvoices(LocalDate.now());
        for (Invoice invoice : overdue) {
            invoice.setStatus(InvoiceStatus.OVERDUE);
        }
        invoiceRepository.saveAll(overdue);
        for (Invoice invoice : overdue) {
            workflowEngineService.evaluate(
                    WorkflowTriggerType.INVOICE_OVERDUE,
                    "Invoice",
                    invoice.getId(),
                    Map.of(
                            "status", "OVERDUE",
                            "invoiceNumber", invoice.getInvoiceNumber()
                    )
            );
            Set<Long> overdueRecipients = new LinkedHashSet<>();
            if (invoice.getCreatedBy() != null) {
                overdueRecipients.add(invoice.getCreatedBy().getId());
            }
            if (invoice.getDeal() != null && invoice.getDeal().getAssignedTo() != null) {
                overdueRecipients.add(invoice.getDeal().getAssignedTo().getId());
            }
            for (Long recipientId : overdueRecipients) {
                eventPublisher.publishEvent(new CrmNotificationEvent(
                        recipientId,
                        "Invoice Overdue",
                        "Invoice " + invoice.getInvoiceNumber() + " has passed its due date.",
                        NotificationType.INVOICE_ISSUED,
                        "Invoice",
                        invoice.getId()
                ));
            }
        }
        return overdue.size();
    }

    private void notifyInvoiceStakeholders(
            Invoice invoice,
            User actorUser,
            String title,
            String message,
            NotificationType type
    ) {
        Set<Long> recipients = new LinkedHashSet<>();
        if (invoice.getDeal() != null && invoice.getDeal().getAssignedTo() != null
                && !invoice.getDeal().getAssignedTo().getId().equals(actorUser.getId())) {
            recipients.add(invoice.getDeal().getAssignedTo().getId());
        }
        if (invoice.getCreatedBy() != null && !invoice.getCreatedBy().getId().equals(actorUser.getId())) {
            recipients.add(invoice.getCreatedBy().getId());
        }
        for (Long userId : recipients) {
            eventPublisher.publishEvent(new CrmNotificationEvent(
                    userId,
                    title,
                    message,
                    type,
                    "Invoice",
                    invoice.getId()
            ));
        }
    }

    private String generateInvoiceNumber() {
        return "INV-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }
}