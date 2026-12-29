package com.crm.backend.modules.module03_lead_management.repository;

import com.crm.backend.modules.module01_auth_user_management.entity.RoleName;
import com.crm.backend.modules.module03_lead_management.entity.Lead;
import com.crm.backend.modules.module03_lead_management.entity.LeadPriority;
import com.crm.backend.modules.module03_lead_management.entity.LeadStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface LeadRepository extends JpaRepository<Lead, Long> {

    boolean existsByEmailIgnoreCaseAndIsArchivedFalse(String email);

    boolean existsByEmailIgnoreCaseAndIdNotAndIsArchivedFalse(String email, Long id);

    boolean existsByPhoneAndIsArchivedFalse(String phone);

    boolean existsByPhoneAndIdNotAndIsArchivedFalse(String phone, Long id);

    @Query("""
            SELECT l FROM Lead l
            LEFT JOIN FETCH l.source
            LEFT JOIN FETCH l.assignedTo
            LEFT JOIN FETCH l.createdBy
            LEFT JOIN FETCH l.convertedCompany
            WHERE l.id = :id
            """)
    Optional<Lead> findByIdWithDetails(@Param("id") Long id);

    default Page<Lead> searchLeads(
            String search,
            LeadStatus status,
            LeadPriority priority,
            Long sourceId,
            Long assignedToId,
            Boolean archived,
            boolean excludeSuperAdmin,
            Pageable pageable
    ) {
        return searchLeadsWithExcludedRole(
                search, status, priority, sourceId, assignedToId, archived,
                excludeSuperAdmin ? RoleName.SUPER_ADMIN : null, pageable
        );
    }

    @Query(
            value = """
                    SELECT l FROM Lead l
                    LEFT JOIN FETCH l.source s
                    LEFT JOIN FETCH l.assignedTo a
                    LEFT JOIN a.role ar
                    LEFT JOIN FETCH l.createdBy cb
                    LEFT JOIN cb.role cbr
                    LEFT JOIN FETCH l.convertedCompany cc
                    WHERE (:archived IS NULL OR l.isArchived = :archived)
                      AND (:status IS NULL OR l.status = :status)
                      AND (:priority IS NULL OR l.priority = :priority)
                      AND (:sourceId IS NULL OR s.id = :sourceId)
                      AND (:assignedToId IS NULL OR a.id = :assignedToId)
                      AND (:excludedRole IS NULL
                           OR ((a IS NULL OR ar.name <> :excludedRole)
                               AND (a IS NOT NULL OR cb IS NULL OR cbr.name <> :excludedRole)))
                      AND (:search IS NULL
                           OR LOWER(l.firstName) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(l.lastName) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(l.email) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(l.phone) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(l.companyName) LIKE LOWER(CONCAT('%', :search, '%')))
                    """,
            countQuery = """
                    SELECT COUNT(l) FROM Lead l
                    LEFT JOIN l.source s
                    LEFT JOIN l.assignedTo a
                    LEFT JOIN a.role ar
                    LEFT JOIN l.createdBy cb
                    LEFT JOIN cb.role cbr
                    WHERE (:archived IS NULL OR l.isArchived = :archived)
                      AND (:status IS NULL OR l.status = :status)
                      AND (:priority IS NULL OR l.priority = :priority)
                      AND (:sourceId IS NULL OR s.id = :sourceId)
                      AND (:assignedToId IS NULL OR a.id = :assignedToId)
                      AND (:excludedRole IS NULL
                           OR ((a IS NULL OR ar.name <> :excludedRole)
                               AND (a IS NOT NULL OR cb IS NULL OR cbr.name <> :excludedRole)))
                      AND (:search IS NULL
                           OR LOWER(l.firstName) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(l.lastName) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(l.email) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(l.phone) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(l.companyName) LIKE LOWER(CONCAT('%', :search, '%')))
                    """
    )
    Page<Lead> searchLeadsWithExcludedRole(
            @Param("search") String search,
            @Param("status") LeadStatus status,
            @Param("priority") LeadPriority priority,
            @Param("sourceId") Long sourceId,
            @Param("assignedToId") Long assignedToId,
            @Param("archived") Boolean archived,
            @Param("excludedRole") RoleName excludedRole,
            Pageable pageable
    );

    default List<Lead> findAllForExport(
            LeadStatus status,
            Long assignedToId,
            Boolean archived,
            boolean excludeSuperAdmin
    ) {
        return findAllForExportWithExcludedRole(
                status, assignedToId, archived, excludeSuperAdmin ? RoleName.SUPER_ADMIN : null
        );
    }

    @Query("""
            SELECT l FROM Lead l
            LEFT JOIN FETCH l.source s
            LEFT JOIN FETCH l.assignedTo a
            LEFT JOIN a.role ar
            LEFT JOIN FETCH l.createdBy cb
            LEFT JOIN cb.role cbr
            WHERE (:archived IS NULL OR l.isArchived = :archived)
              AND (:status IS NULL OR l.status = :status)
              AND (:assignedToId IS NULL OR a.id = :assignedToId)
              AND (:excludedRole IS NULL
                   OR ((a IS NULL OR ar.name <> :excludedRole)
                       AND (a IS NOT NULL OR cb IS NULL OR cbr.name <> :excludedRole)))
            ORDER BY l.createdAt DESC
            """)
    List<Lead> findAllForExportWithExcludedRole(
            @Param("status") LeadStatus status,
            @Param("assignedToId") Long assignedToId,
            @Param("archived") Boolean archived,
            @Param("excludedRole") RoleName excludedRole
    );
}