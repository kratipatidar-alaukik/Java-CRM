package com.crm.backend.modules.module13_product_service_management;

import com.crm.backend.common.exception.CrmException;
import com.crm.backend.modules.module01_auth_user_management.entity.Role;
import com.crm.backend.modules.module01_auth_user_management.entity.RoleName;
import com.crm.backend.modules.module01_auth_user_management.entity.User;
import com.crm.backend.modules.module01_auth_user_management.repository.UserRepository;
import com.crm.backend.modules.module01_auth_user_management.service.AuditLogService;
import com.crm.backend.modules.module13_product_service_management.dto.product.ProductRequest;
import com.crm.backend.modules.module13_product_service_management.dto.product.ProductResponse;
import com.crm.backend.modules.module13_product_service_management.entity.Product;
import com.crm.backend.modules.module13_product_service_management.entity.ProductCategory;
import com.crm.backend.modules.module13_product_service_management.mapper.ProductCategoryMapper;
import com.crm.backend.modules.module13_product_service_management.mapper.ProductMapper;
import com.crm.backend.modules.module13_product_service_management.repository.ProductCategoryRepository;
import com.crm.backend.modules.module13_product_service_management.repository.ProductRepository;
import com.crm.backend.modules.module13_product_service_management.service.ProductCategoryService;
import com.crm.backend.modules.module13_product_service_management.service.ProductService;
import com.crm.backend.modules.module13_product_service_management.validation.ProductValidator;
import com.crm.backend.security.principal.CustomUserDetails;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock private ProductRepository productRepository;
    @Mock private ProductCategoryRepository categoryRepository;
    @Mock private UserRepository userRepository;
    @Mock private ProductValidator productValidator;
    @Spy  private ProductMapper productMapper = new ProductMapper();
    @Spy  private ProductCategoryMapper categoryMapper = new ProductCategoryMapper();
    @Mock private AuditLogService auditLogService;

    @InjectMocks
    private ProductService productService;

    @InjectMocks
    private ProductCategoryService categoryService;

    @Test
    void createProductNormalizesSkuToUppercase() {
        User admin = makeAdmin();
        CustomUserDetails actor = CustomUserDetails.from(admin);

        ProductCategory cat = new ProductCategory();
        cat.setId(1L);
        cat.setName("SaaS Licenses");

        ProductRequest req = new ProductRequest();
        req.setName("CRM Pro Annual");
        req.setSku("crm-pro-01");
        req.setCategoryId(1L);
        req.setPrice(new BigDecimal("499.00"));
        req.setTaxRate(new BigDecimal("18.00"));

        when(productValidator.validateForCreate(req)).thenReturn(cat);
        when(userRepository.findById(1L)).thenReturn(Optional.of(admin));
        when(productRepository.save(any(Product.class))).thenAnswer(inv -> {
            Product p = inv.getArgument(0);
            p.setId(10L);
            return p;
        });

        ProductResponse res = productService.createProduct(req, actor, "127.0.0.1");

        assertEquals(10L, res.getId());
        assertEquals("CRM-PRO-01", res.getSku());
        assertEquals("SaaS Licenses", res.getCategoryName());
    }

    @Test
    void deleteCategoryInUseThrowsConflict() {
        User admin = makeAdmin();
        CustomUserDetails actor = CustomUserDetails.from(admin);

        ProductCategory cat = new ProductCategory();
        cat.setId(2L);
        cat.setName("Consulting");

        when(categoryRepository.findById(2L)).thenReturn(Optional.of(cat));
        when(productRepository.existsByCategoryId(2L)).thenReturn(true);

        CrmException ex = assertThrows(
                CrmException.class,
                () -> categoryService.deleteCategory(2L, actor, "127.0.0.1")
        );
        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    }

    private User makeAdmin() {
        Role role = new Role();
        role.setId(2L);
        role.setName(RoleName.ADMIN);
        role.setHierarchyLevel(2);
        role.setPermissions(Set.of());

        User user = new User();
        user.setId(1L);
        user.setFirstName("Admin");
        user.setLastName("User");
        user.setEmail("admin@crm.com");
        user.setPasswordHash("hashed");
        user.setRole(role);
        user.setIsActive(true);
        user.setTokenVersion(0);
        return user;
    }
}