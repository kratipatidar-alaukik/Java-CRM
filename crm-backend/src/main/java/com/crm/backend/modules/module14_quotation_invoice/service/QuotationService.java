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
import com.crm.backend.modules.module14_quotation_invoice.dto.invoice.InvoiceResponse;
import com.crm.backend.modules.module14_quotation_invoice.dto.quotation.CreateQuotationRequest;
import com.crm.backend.modules.module14_quotation_invoice.dto.quotation.LineItemRequest;
import com.crm.backend.modules.module14_quotation_invoice.dto.quotation.QuotationResponse;
import com.crm.backend.modules.module14_quotation_invoice.entity.Quotation;
import com.crm.backend.modules.module14_quotation_invoice.entity.QuotationItem;
import com.crm.backend.modules.module14_quotation_invoice.entity.QuotationStatus;
import com.crm.backend.modules.module14_quotation_invoice.mapper.QuotationMapper;
import com.crm.backend.modules.module14_quotation_invoice.repository.QuotationRepository;
import com.crm.backend.security.principal.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class QuotationService {

    private final QuotationRepository quotationRepository;
    private final CompanyRepository companyRepository;
    private final DealRepository dealRepository;
    private final UserRepository userRepository;
    private final BillingCalculationService billingService;
    private final QuotationMapper quotationMapper;
    private final InvoiceService invoiceService;
    private final AuditLogService auditLogService;

    @Transactional
    public QuotationResponse createQuotation(
            CreateQuotationRequest request,
            CustomUserDetails actor,
            String ipAddress
    ) {
        User actorUser = userRepository.findById(actor.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));

        Quotation quotation = new Quotation();
        quotation.setQuotationNumber(generateQuotationNumber());
        quotation.setStatus(QuotationStatus.DRAFT);
        quotation.setCreatedBy(actorUser);
        applyDetailsAndItems(quotation, request);

        Quotation saved = quotationRepository.save(quotation);

        auditLogService.log(
                actorUser,
                "QUOTATION_CREATED",
                "Quotation",
                saved.getId(),
                "{\"number\":\"" + saved.getQuotationNumber() + "\",\"total\":" + saved.getTotalAmount() + "}",
                ipAddress
        );

        return quotationMapper.toResponse(saved, true);
    }

    @Transactional(readOnly = true)
    public PagedResponse<QuotationResponse> listQuotations(
            String search,
            QuotationStatus status,
            Long companyId,
            Long dealId,
            Pageable pageable
    ) {
        String normalizedSearch = (search == null || search.isBlank()) ? null : search.trim();
        Page<QuotationResponse> page = quotationRepository
                .searchQuotations(normalizedSearch, status, companyId, dealId, pageable)
                .map(q -> quotationMapper.toResponse(q, false));
        return PagedResponse.from(page);
    }

    @Transactional(readOnly = true)
    public QuotationResponse getQuotationById(Long id) {
        Quotation quotation = quotationRepository.findByIdWithDetails(id)
                .orElseThrow(() -> CrmException.notFound("Quotation not found with id: " + id));
        return quotationMapper.toResponse(quotation, true);
    }

    @Transactional
    public QuotationResponse updateQuotation(
            Long id,
            CreateQuotationRequest request,
            CustomUserDetails actor,
            String ipAddress
    ) {
        Quotation quotation = quotationRepository.findByIdWithDetails(id)
                .orElseThrow(() -> CrmException.notFound("Quotation not found with id: " + id));

        if (quotation.getStatus() != QuotationStatus.DRAFT) {
            throw CrmException.badRequest("Only DRAFT quotations can be edited");
        }

        User actorUser = userRepository.findById(actor.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));

        quotation.clearItems();
        applyDetailsAndItems(quotation, request);

        Quotation saved = quotationRepository.save(quotation);

        auditLogService.log(
                actorUser,
                "QUOTATION_UPDATED",
                "Quotation",
                saved.getId(),
                "{\"number\":\"" + saved.getQuotationNumber() + "\"}",
                ipAddress
        );

        return quotationMapper.toResponse(saved, true);
    }

    @Transactional
    public QuotationResponse updateStatus(
            Long id,
            QuotationStatus newStatus,
            CustomUserDetails actor,
            String ipAddress
    ) {
        Quotation quotation = quotationRepository.findByIdWithDetails(id)
                .orElseThrow(() -> CrmException.notFound("Quotation not found with id: " + id));

        validateStatusTransition(quotation.getStatus(), newStatus);

        User actorUser = userRepository.findById(actor.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));

        QuotationStatus oldStatus = quotation.getStatus();
        quotation.setStatus(newStatus);
        Quotation saved = quotationRepository.save(quotation);

        auditLogService.log(
                actorUser,
                "QUOTATION_STATUS_UPDATED",
                "Quotation",
                saved.getId(),
                "{\"from\":\"" + oldStatus + "\",\"to\":\"" + newStatus + "\"}",
                ipAddress
        );

        return quotationMapper.toResponse(saved, true);
    }

    @Transactional
    public InvoiceResponse convertToInvoice(
            Long quotationId,
            LocalDate dueDate,
            CustomUserDetails actor,
            String ipAddress
    ) {
        Quotation quotation = quotationRepository.findByIdWithDetails(quotationId)
                .orElseThrow(() -> CrmException.notFound("Quotation not found with id: " + quotationId));

        if (quotation.getStatus() != QuotationStatus.ACCEPTED) {
            throw CrmException.badRequest("Only ACCEPTED quotations can be converted to an invoice");
        }

        User actorUser = userRepository.findById(actor.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));

        return invoiceService.createFromQuotation(quotation, dueDate, actorUser, ipAddress);
    }

    private void applyDetailsAndItems(Quotation quotation, CreateQuotationRequest request) {
        Company company = request.getCompanyId() != null
                ? companyRepository.findById(request.getCompanyId())
                        .orElseThrow(() -> CrmException.notFound("Company not found with id: " + request.getCompanyId()))
                : null;

        Deal deal = request.getDealId() != null
                ? dealRepository.findById(request.getDealId())
                        .orElseThrow(() -> CrmException.notFound("Deal not found with id: " + request.getDealId()))
                : null;

        quotation.setCompany(company);
        quotation.setContactId(request.getContactId());
        quotation.setDeal(deal);
        quotation.setValidUntil(request.getValidUntil());
        quotation.setNotes(request.getNotes() != null ? request.getNotes().trim() : null);

        List<BillingCalculationService.LineCalculation> calcs = new ArrayList<>();
        for (LineItemRequest itemReq : request.getItems()) {
            BillingCalculationService.LineCalculation calc = billingService.calculateLine(itemReq);
            calcs.add(calc);

            QuotationItem item = new QuotationItem();
            item.setProductId(itemReq.getProductId());
            item.setItemName(itemReq.getItemName().trim());
            item.setDescription(itemReq.getDescription() != null ? itemReq.getDescription().trim() : null);
            item.setQuantity(itemReq.getQuantity());
            item.setUnitPrice(billingService.scale(itemReq.getUnitPrice()));
            item.setTaxRate(billingService.scale(itemReq.getTaxRate()));
            item.setDiscountAmount(calc.getDiscount());
            item.setLineTotal(calc.getLineTotal());
            quotation.addItem(item);
        }

        BillingCalculationService.DocumentTotals totals = billingService.calculateTotals(calcs);
        quotation.setSubtotal(totals.getSubtotal());
        quotation.setDiscountAmount(totals.getDiscountAmount());
        quotation.setTaxAmount(totals.getTaxAmount());
        quotation.setTotalAmount(totals.getTotalAmount());
    }

    private void validateStatusTransition(QuotationStatus current, QuotationStatus target) {
        if (current == target) {
            return;
        }
        boolean valid = switch (current) {
            case DRAFT -> target == QuotationStatus.SENT;
            case SENT -> target == QuotationStatus.ACCEPTED
                    || target == QuotationStatus.REJECTED
                    || target == QuotationStatus.EXPIRED;
            case ACCEPTED, REJECTED, EXPIRED -> false;
        };
        if (!valid) {
            throw CrmException.badRequest("Invalid quotation status transition: " + current + " -> " + target);
        }
    }

    private String generateQuotationNumber() {
        return "QT-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }
}