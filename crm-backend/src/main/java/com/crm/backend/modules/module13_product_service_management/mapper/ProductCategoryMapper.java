package com.crm.backend.modules.module13_product_service_management.mapper;

import com.crm.backend.modules.module13_product_service_management.dto.category.ProductCategoryResponse;
import com.crm.backend.modules.module13_product_service_management.entity.ProductCategory;
import org.springframework.stereotype.Component;

@Component
public class ProductCategoryMapper {

    public ProductCategoryResponse toResponse(ProductCategory category, long productCount) {
        return ProductCategoryResponse.builder()
                .id(category.getId())
                .name(category.getName())
                .description(category.getDescription())
                .productCount(productCount)
                .createdAt(category.getCreatedAt())
                .updatedAt(category.getUpdatedAt())
                .build();
    }
}