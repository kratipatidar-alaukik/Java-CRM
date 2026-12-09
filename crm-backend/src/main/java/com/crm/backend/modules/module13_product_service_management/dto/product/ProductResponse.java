package com.crm.backend.modules.module13_product_service_management.dto.product;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.Instant;

@Getter
@Builder
public class ProductResponse {

    private final Long id;
    private final String name;
    private final String description;
    private final String sku;
    private final Long categoryId;
    private final String categoryName;
    private final BigDecimal price;
    private final BigDecimal taxRate;
    private final Boolean isActive;
    private final Instant createdAt;
    private final Instant updatedAt;
}