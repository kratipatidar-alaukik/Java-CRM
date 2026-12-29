package com.crm.backend.modules.module13_product_service_management.validation;

import com.crm.backend.common.exception.CrmException;
import com.crm.backend.modules.module13_product_service_management.dto.product.ProductRequest;
import com.crm.backend.modules.module13_product_service_management.entity.ProductCategory;
import com.crm.backend.modules.module13_product_service_management.repository.ProductCategoryRepository;
import com.crm.backend.modules.module13_product_service_management.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
@RequiredArgsConstructor
public class ProductValidator {

    private final ProductRepository productRepository;
    private final ProductCategoryRepository categoryRepository;

    public ProductCategory validateForCreate(ProductRequest request) {
        validatePriceAndTax(request);

        String sku = request.getSku().trim().toUpperCase();
        if (productRepository.existsBySkuIgnoreCase(sku)) {
            throw CrmException.conflict("A product with SKU '" + sku + "' already exists");
        }

        return categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> CrmException.notFound("Product category not found with id: " + request.getCategoryId()));
    }

    public ProductCategory validateForUpdate(Long productId, ProductRequest request) {
        validatePriceAndTax(request);

        String sku = request.getSku().trim().toUpperCase();
        if (productRepository.existsBySkuIgnoreCaseAndIdNot(sku, productId)) {
            throw CrmException.conflict("Another product with SKU '" + sku + "' already exists");
        }

        return categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> CrmException.notFound("Product category not found with id: " + request.getCategoryId()));
    }

    private void validatePriceAndTax(ProductRequest request) {
        if (request.getPrice() == null || request.getPrice().compareTo(BigDecimal.ZERO) <= 0) {
            throw CrmException.badRequest("Product price must be greater than 0");
        }
        if (request.getTaxRate() != null && request.getTaxRate().compareTo(BigDecimal.ZERO) < 0) {
            throw CrmException.badRequest("Tax rate cannot be negative");
        }
    }
}