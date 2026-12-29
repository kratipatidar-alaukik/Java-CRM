package com.crm.backend.modules.module13_product_service_management.dto.product;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@Builder
public class ProductSummaryResponse {

    private final Long id;
    private final String name;
    private final String sku;
    private final String categoryName;
    private final BigDecimal price;
    private final BigDecimal taxRate;
}