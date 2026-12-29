package com.crm.backend.modules.module13_product_service_management.service;

import com.crm.backend.common.dto.PagedResponse;
import com.crm.backend.common.exception.CrmException;
import com.crm.backend.modules.module01_auth_user_management.entity.User;
import com.crm.backend.modules.module01_auth_user_management.repository.UserRepository;
import com.crm.backend.modules.module01_auth_user_management.service.AuditLogService;
import com.crm.backend.modules.module13_product_service_management.dto.product.ProductRequest;
import com.crm.backend.modules.module13_product_service_management.dto.product.ProductResponse;
import com.crm.backend.modules.module13_product_service_management.dto.product.ProductSummaryResponse;
import com.crm.backend.modules.module13_product_service_management.entity.Product;
import com.crm.backend.modules.module13_product_service_management.entity.ProductCategory;
import com.crm.backend.modules.module13_product_service_management.mapper.ProductMapper;
import com.crm.backend.modules.module13_product_service_management.repository.ProductRepository;
import com.crm.backend.modules.module13_product_service_management.validation.ProductValidator;
import com.crm.backend.security.principal.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final ProductValidator productValidator;
    private final ProductMapper productMapper;
    private final AuditLogService auditLogService;

    @Transactional
    public ProductResponse createProduct(ProductRequest request, CustomUserDetails actor, String ipAddress) {
        ProductCategory category = productValidator.validateForCreate(request);

        Product product = new Product();
        product.setName(request.getName().trim());
        product.setDescription(trimOrNull(request.getDescription()));
        product.setSku(request.getSku().trim().toUpperCase());
        product.setCategory(category);
        product.setPrice(request.getPrice());
        product.setTaxRate(request.getTaxRate() != null ? request.getTaxRate() : BigDecimal.ZERO);
        product.setIsActive(request.getIsActive() != null ? request.getIsActive() : true);

        Product saved = productRepository.save(product);
        logAudit(actor, "PRODUCT_CREATED", saved.getId(), "{\"sku\":\"" + saved.getSku() + "\"}", ipAddress);

        return productMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public PagedResponse<ProductResponse> listProducts(
            String search,
            Long categoryId,
            Boolean activeOnly,
            Pageable pageable
    ) {
        String normalizedSearch = trimOrNull(search);
        Page<ProductResponse> page = productRepository
                .searchProducts(normalizedSearch, categoryId, activeOnly, pageable)
                .map(productMapper::toResponse);
        return PagedResponse.from(page);
    }

    @Transactional(readOnly = true)
    public List<ProductSummaryResponse> listActiveSummaries() {
        return productRepository.findAllActiveWithCategory().stream()
                .map(productMapper::toSummaryResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProductResponse getProductById(Long id) {
        Product product = productRepository.findByIdWithCategory(id)
                .orElseThrow(() -> CrmException.notFound("Product not found with id: " + id));
        return productMapper.toResponse(product);
    }

    @Transactional
    public ProductResponse updateProduct(Long id, ProductRequest request, CustomUserDetails actor, String ipAddress) {
        Product product = productRepository.findByIdWithCategory(id)
                .orElseThrow(() -> CrmException.notFound("Product not found with id: " + id));

        ProductCategory category = productValidator.validateForUpdate(id, request);

        product.setName(request.getName().trim());
        product.setDescription(trimOrNull(request.getDescription()));
        product.setSku(request.getSku().trim().toUpperCase());
        product.setCategory(category);
        product.setPrice(request.getPrice());
        product.setTaxRate(request.getTaxRate() != null ? request.getTaxRate() : BigDecimal.ZERO);
        if (request.getIsActive() != null) {
            product.setIsActive(request.getIsActive());
        }

        Product saved = productRepository.save(product);
        logAudit(actor, "PRODUCT_UPDATED", saved.getId(), "{\"sku\":\"" + saved.getSku() + "\"}", ipAddress);

        return productMapper.toResponse(saved);
    }

    @Transactional
    public ProductResponse updateProductStatus(Long id, boolean isActive, CustomUserDetails actor, String ipAddress) {
        Product product = productRepository.findByIdWithCategory(id)
                .orElseThrow(() -> CrmException.notFound("Product not found with id: " + id));

        product.setIsActive(isActive);
        Product saved = productRepository.save(product);
        logAudit(actor, "PRODUCT_STATUS_UPDATED", saved.getId(), "{\"isActive\":" + isActive + "}", ipAddress);

        return productMapper.toResponse(saved);
    }

    private void logAudit(CustomUserDetails actor, String action, Long entityId, String details, String ip) {
        User actorUser = userRepository.findById(actor.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));
        auditLogService.log(actorUser, action, "Product", entityId, details, ip);
    }

    private String trimOrNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}