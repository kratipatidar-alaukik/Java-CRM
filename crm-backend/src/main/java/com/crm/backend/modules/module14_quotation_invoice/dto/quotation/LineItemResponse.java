package com.crm.backend.modules.module14_quotation_invoice.dto.quotation;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@Builder
public class LineItemResponse {

    private final Long id;
    private final Long productId;
    private final String itemName;
    private final String description;
    private final Integer quantity;
    private final BigDecimal unitPrice;
    private final BigDecimal taxRate;
    private final BigDecimal discountAmount;
    private final BigDecimal lineTotal;
}