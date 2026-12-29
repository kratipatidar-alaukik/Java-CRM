package com.crm.backend.modules.module14_quotation_invoice.dto.invoice;

import com.crm.backend.modules.module14_quotation_invoice.dto.quotation.LineItemResponse;
import com.crm.backend.modules.module14_quotation_invoice.entity.InvoiceStatus;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Getter
@Builder
public class InvoiceResponse {

    private final Long id;
    private final String invoiceNumber;
    private final Long quotationId;
    private final String quotationNumber;
    private final Long companyId;
    private final String companyName;
    private final Long contactId;
    private final Long dealId;
    private final String dealName;
    private final Long createdById;
    private final String createdByName;
    private final InvoiceStatus status;
    private final BigDecimal subtotal;
    private final BigDecimal discountAmount;
    private final BigDecimal taxAmount;
    private final BigDecimal totalAmount;
    private final BigDecimal amountPaid;
    private final BigDecimal amountDue;
    private final LocalDate issueDate;
    private final LocalDate dueDate;
    private final Instant paidAt;
    private final String notes;
    private final List<LineItemResponse> items;
    private final Instant createdAt;
    private final Instant updatedAt;
}