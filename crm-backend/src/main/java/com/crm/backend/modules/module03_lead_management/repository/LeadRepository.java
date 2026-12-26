package com.crm.backend.modules.module03_lead_management.repository;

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

    @Query(
            value = """
                    SELECT l FROM Lead l
                    LEFT JOIN FETCH l.source s
                    LEFT JOIN FETCH l.assignedTo a
                    LEFT JOIN FETCH l.createdBy cb
                    LEFT JOIN FETCH l.convertedCompany cc
                    WHERE (:archived IS NULL OR l.isArchived = :archived)
                      AND (:status IS NULL OR l.status = :status)
                      AND (:priority IS NULL OR l.priority = :priority)
                      AND (:sourceId IS NULL OR s.id = :sourceId)
                      AND (:assignedToId IS NULL OR a.id = :assignedToId)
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
                    WHERE (:archived IS NULL OR l.isArchived = :archived)
                      AND (:status IS NULL OR l.status = :status)
                      AND (:priority IS NULL OR l.priority = :priority)
                      AND (:sourceId IS NULL OR s.id = :sourceId)
                      AND (:assignedToId IS NULL OR a.id = :assignedToId)
                      AND (:search IS NULL
                           OR LOWER(l.firstName) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(l.lastName) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(l.email) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(l.phone) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(l.companyName) LIKE LOWER(CONCAT('%', :search, '%')))
                    """
    )
    Page<Lead> searchLeads(
            @Param("search") String search,
            @Param("status") LeadStatus status,
            @Param("priority") LeadPriority priority,
            @Param("sourceId") Long sourceId,
            @Param("assignedToId") Long assignedToId,
            @Param("archived") Boolean archived,
            Pageable pageable
    );

    @Query("""
            SELECT l FROM Lead l
            LEFT JOIN FETCH l.source s
            LEFT JOIN FETCH l.assignedTo a
            WHERE (:archived IS NULL OR l.isArchived = :archived)
              AND (:status IS NULL OR l.status = :status)
              AND (:assignedToId IS NULL OR a.id = :assignedToId)
            ORDER BY l.createdAt DESC
            """)
    List<Lead> findAllForExport(
            @Param("status") LeadStatus status,
            @Param("assignedToId") Long assignedToId,
            @Param("archived") Boolean archived
    );
}