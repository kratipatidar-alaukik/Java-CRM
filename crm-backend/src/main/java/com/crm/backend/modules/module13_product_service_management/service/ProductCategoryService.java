package com.crm.backend.modules.module13_product_service_management.service;

import com.crm.backend.common.exception.CrmException;
import com.crm.backend.modules.module01_auth_user_management.entity.User;
import com.crm.backend.modules.module01_auth_user_management.repository.UserRepository;
import com.crm.backend.modules.module01_auth_user_management.service.AuditLogService;
import com.crm.backend.modules.module13_product_service_management.dto.category.ProductCategoryRequest;
import com.crm.backend.modules.module13_product_service_management.dto.category.ProductCategoryResponse;
import com.crm.backend.modules.module13_product_service_management.entity.ProductCategory;
import com.crm.backend.modules.module13_product_service_management.mapper.ProductCategoryMapper;
import com.crm.backend.modules.module13_product_service_management.repository.ProductCategoryRepository;
import com.crm.backend.modules.module13_product_service_management.repository.ProductRepository;
import com.crm.backend.security.principal.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ProductCategoryService {

    private final ProductCategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final ProductCategoryMapper categoryMapper;
    private final AuditLogService auditLogService;

    @Transactional(readOnly = true)
    public List<ProductCategoryResponse> listCategories() {
        return categoryRepository.findAllByOrderByNameAsc().stream()
                .map(cat -> categoryMapper.toResponse(cat, productRepository.countByCategoryId(cat.getId())))
                .toList();
    }

    @Transactional
    public ProductCategoryResponse createCategory(
            ProductCategoryRequest request,
            CustomUserDetails actor,
            String ipAddress
    ) {
        String name = request.getName().trim();
        if (categoryRepository.existsByNameIgnoreCase(name)) {
            throw CrmException.conflict("Product category '" + name + "' already exists");
        }

        ProductCategory category = new ProductCategory();
        category.setName(name);
        category.setDescription(trimOrNull(request.getDescription()));

        ProductCategory saved = categoryRepository.save(category);
        logAudit(actor, "PRODUCT_CATEGORY_CREATED", saved.getId(), "{\"name\":\"" + saved.getName() + "\"}", ipAddress);

        return categoryMapper.toResponse(saved, 0L);
    }

    @Transactional
    public ProductCategoryResponse updateCategory(
            Long id,
            ProductCategoryRequest request,
            CustomUserDetails actor,
            String ipAddress
    ) {
        ProductCategory category = categoryRepository.findById(id)
                .orElseThrow(() -> CrmException.notFound("Product category not found with id: " + id));

        String name = request.getName().trim();
        if (categoryRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw CrmException.conflict("Another category named '" + name + "' already exists");
        }

        category.setName(name);
        category.setDescription(trimOrNull(request.getDescription()));

        ProductCategory saved = categoryRepository.save(category);
        logAudit(actor, "PRODUCT_CATEGORY_UPDATED", saved.getId(), "{\"name\":\"" + saved.getName() + "\"}", ipAddress);

        return categoryMapper.toResponse(saved, productRepository.countByCategoryId(saved.getId()));
    }

    @Transactional
    public void deleteCategory(Long id, CustomUserDetails actor, String ipAddress) {
        ProductCategory category = categoryRepository.findById(id)
                .orElseThrow(() -> CrmException.notFound("Product category not found with id: " + id));

        if (productRepository.existsByCategoryId(id)) {
            throw CrmException.conflict("Cannot delete category '" + category.getName() + "' because products are still assigned to it");
        }

        categoryRepository.delete(category);
        logAudit(actor, "PRODUCT_CATEGORY_DELETED", id, "{\"name\":\"" + category.getName() + "\"}", ipAddress);
    }

    private void logAudit(CustomUserDetails actor, String action, Long entityId, String details, String ip) {
        User actorUser = userRepository.findById(actor.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));
        auditLogService.log(actorUser, action, "ProductCategory", entityId, details, ip);
    }

    private String trimOrNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}