package com.crm.backend.modules.module13_product_service_management.repository;

import com.crm.backend.modules.module13_product_service_management.entity.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {

    boolean existsBySkuIgnoreCase(String sku);

    boolean existsBySkuIgnoreCaseAndIdNot(String sku, Long id);

    boolean existsByCategoryId(Long categoryId);

    long countByCategoryId(Long categoryId);

    long countByIsActiveTrue();

    @Query("""
            SELECT p FROM Product p
            JOIN FETCH p.category
            WHERE p.id = :id
            """)
    Optional<Product> findByIdWithCategory(@Param("id") Long id);

    @Query("""
            SELECT p FROM Product p
            JOIN FETCH p.category
            WHERE p.isActive = true
            ORDER BY p.name ASC
            """)
    List<Product> findAllActiveWithCategory();

    @Query(
            value = """
                    SELECT p FROM Product p
                    JOIN FETCH p.category c
                    WHERE (:categoryId IS NULL OR c.id = :categoryId)
                      AND (:activeOnly IS NULL OR p.isActive = :activeOnly)
                      AND (:search IS NULL
                           OR LOWER(p.name) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(p.sku) LIKE LOWER(CONCAT('%', :search, '%')))
                    """,
            countQuery = """
                    SELECT COUNT(p) FROM Product p
                    JOIN p.category c
                    WHERE (:categoryId IS NULL OR c.id = :categoryId)
                      AND (:activeOnly IS NULL OR p.isActive = :activeOnly)
                      AND (:search IS NULL
                           OR LOWER(p.name) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(p.sku) LIKE LOWER(CONCAT('%', :search, '%')))
                    """
    )
    Page<Product> searchProducts(
            @Param("search") String search,
            @Param("categoryId") Long categoryId,
            @Param("activeOnly") Boolean activeOnly,
            Pageable pageable
    );
}