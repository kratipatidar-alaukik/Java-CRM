package com.crm.backend.modules.module05_company_management.repository;

import com.crm.backend.modules.module01_auth_user_management.entity.RoleName;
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

    default Page<Company> searchCompanies(
            String search,
            String industry,
            CompanySize companySize,
            Boolean activeOnly,
            Long ownerId,
            boolean excludeSuperAdmin,
            Pageable pageable
    ) {
        return searchCompaniesWithExcludedRole(
                search, industry, companySize, activeOnly, ownerId,
                excludeSuperAdmin ? RoleName.SUPER_ADMIN : null, pageable
        );
    }

    @Query(
            value = """
                    SELECT c FROM Company c
                    LEFT JOIN FETCH c.owner o
                    LEFT JOIN o.role r
                    WHERE (:activeOnly IS NULL OR c.isActive = :activeOnly)
                      AND (:industry IS NULL OR LOWER(c.industry) = LOWER(:industry))
                      AND (:companySize IS NULL OR c.companySize = :companySize)
                      AND (:ownerId IS NULL OR o.id = :ownerId)
                      AND (:excludedRole IS NULL OR o IS NULL OR r.name <> :excludedRole)
                      AND (:search IS NULL
                           OR LOWER(c.name) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(c.industry) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(c.city) LIKE LOWER(CONCAT('%', :search, '%')))
                    """,
            countQuery = """
                    SELECT COUNT(c) FROM Company c
                    LEFT JOIN c.owner o
                    LEFT JOIN o.role r
                    WHERE (:activeOnly IS NULL OR c.isActive = :activeOnly)
                      AND (:industry IS NULL OR LOWER(c.industry) = LOWER(:industry))
                      AND (:companySize IS NULL OR c.companySize = :companySize)
                      AND (:ownerId IS NULL OR o.id = :ownerId)
                      AND (:excludedRole IS NULL OR o IS NULL OR r.name <> :excludedRole)
                      AND (:search IS NULL
                           OR LOWER(c.name) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(c.industry) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(c.city) LIKE LOWER(CONCAT('%', :search, '%')))
                    """
    )
    Page<Company> searchCompaniesWithExcludedRole(
            @Param("search") String search,
            @Param("industry") String industry,
            @Param("companySize") CompanySize companySize,
            @Param("activeOnly") Boolean activeOnly,
            @Param("ownerId") Long ownerId,
            @Param("excludedRole") RoleName excludedRole,
            Pageable pageable
    );

    default long countActiveCompanies(Long ownerId, boolean excludeSuperAdmin) {
        return countActiveCompaniesWithExcludedRole(
                ownerId, excludeSuperAdmin ? RoleName.SUPER_ADMIN : null
        );
    }

    @Query("""
            SELECT COUNT(c) FROM Company c
            LEFT JOIN c.owner o
            LEFT JOIN o.role r
            WHERE c.isActive = true
              AND (:ownerId IS NULL OR o.id = :ownerId)
              AND (:excludedRole IS NULL OR o IS NULL OR r.name <> :excludedRole)
            """)
    long countActiveCompaniesWithExcludedRole(
            @Param("ownerId") Long ownerId,
            @Param("excludedRole") RoleName excludedRole
    );
}