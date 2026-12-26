package com.crm.backend.modules.module14_quotation_invoice.dto.quotation;

import com.crm.backend.modules.module14_quotation_invoice.entity.QuotationStatus;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Getter
@Builder
public class QuotationResponse {

    private final Long id;
    private final String quotationNumber;
    private final Long companyId;
    private final String companyName;
    private final Long contactId;
    private final Long dealId;
    private final String dealName;
    private final Long createdById;
    private final String createdByName;
    private final QuotationStatus status;
    private final BigDecimal subtotal;
    private final BigDecimal discountAmount;
    private final BigDecimal taxAmount;
    private final BigDecimal totalAmount;
    private final LocalDate validUntil;
    private final String notes;
    private final List<LineItemResponse> items;
    private final Instant createdAt;
    private final Instant updatedAt;
}