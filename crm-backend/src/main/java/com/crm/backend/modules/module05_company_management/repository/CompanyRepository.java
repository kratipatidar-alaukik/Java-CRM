package com.crm.backend.modules.module05_company_management.repository;

import com.crm.backend.modules.module05_company_management.entity.Company;
import com.crm.backend.modules.module05_company_management.entity.CompanySize;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CompanyRepository extends JpaRepository<Company, Long> {

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);

    @Query("""
            SELECT c FROM Company c
            LEFT JOIN FETCH c.owner
            WHERE c.id = :id
            """)
    Optional<Company> findByIdWithOwner(@Param("id") Long id);

    List<Company> findByIsActiveTrueOrderByNameAsc();

    @Query(
            value = """
                    SELECT c FROM Company c
                    LEFT JOIN FETCH c.owner o
                    WHERE (:activeOnly IS NULL OR c.isActive = :activeOnly)
                      AND (:industry IS NULL OR LOWER(c.industry) = LOWER(:industry))
                      AND (:companySize IS NULL OR c.companySize = :companySize)
                      AND (:ownerId IS NULL OR o.id = :ownerId)
                      AND (:search IS NULL
                           OR LOWER(c.name) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(c.industry) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(c.city) LIKE LOWER(CONCAT('%', :search, '%')))
                    """,
            countQuery = """
                    SELECT COUNT(c) FROM Company c
                    LEFT JOIN c.owner o
                    WHERE (:activeOnly IS NULL OR c.isActive = :activeOnly)
                      AND (:industry IS NULL OR LOWER(c.industry) = LOWER(:industry))
                      AND (:companySize IS NULL OR c.companySize = :companySize)
                      AND (:ownerId IS NULL OR o.id = :ownerId)
                      AND (:search IS NULL
                           OR LOWER(c.name) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(c.industry) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(c.city) LIKE LOWER(CONCAT('%', :search, '%')))
                    """
    )
    Page<Company> searchCompanies(
            @Param("search") String search,
            @Param("industry") String industry,
            @Param("companySize") CompanySize companySize,
            @Param("activeOnly") Boolean activeOnly,
            @Param("ownerId") Long ownerId,
            Pageable pageable
    );
}