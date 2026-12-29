package com.crm.backend.modules.module13_product_service_management.dto.category;

import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
public class ProductCategoryResponse {

    private final Long id;
    private final String name;
    private final String description;
    private final long productCount;
    private final Instant createdAt;
    private final Instant updatedAt;
}