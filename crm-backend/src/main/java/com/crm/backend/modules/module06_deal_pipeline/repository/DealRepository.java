package com.crm.backend.modules.module06_deal_pipeline.repository;

import com.crm.backend.modules.module01_auth_user_management.entity.RoleName;
import com.crm.backend.modules.module06_deal_pipeline.entity.Deal;
import com.crm.backend.modules.module06_deal_pipeline.entity.DealStage;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DealRepository extends JpaRepository<Deal, Long> {

    @Query("""
            SELECT d FROM Deal d
            LEFT JOIN FETCH d.company
            LEFT JOIN FETCH d.lead
            LEFT JOIN FETCH d.assignedTo
            LEFT JOIN FETCH d.createdBy
            WHERE d.id = :id
            """)
    Optional<Deal> findByIdWithDetails(@Param("id") Long id);

    default Page<Deal> searchDeals(
            String search,
            DealStage stage,
            Long companyId,
            Long assignedToId,
            Boolean archived,
            boolean excludeSuperAdmin,
            Pageable pageable
    ) {
        return searchDealsWithExcludedRole(
                search, stage, companyId, assignedToId, archived,
                excludeSuperAdmin ? RoleName.SUPER_ADMIN : null, pageable
        );
    }

    @Query(
            value = """
                    SELECT d FROM Deal d
                    LEFT JOIN FETCH d.company c
                    LEFT JOIN FETCH d.lead l
                    LEFT JOIN FETCH d.assignedTo a
                    LEFT JOIN a.role ar
                    LEFT JOIN FETCH d.createdBy cb
                    LEFT JOIN cb.role cbr
                    WHERE (:archived IS NULL OR d.isArchived = :archived)
                      AND (:stage IS NULL OR d.stage = :stage)
                      AND (:companyId IS NULL OR c.id = :companyId)
                      AND (:assignedToId IS NULL OR a.id = :assignedToId)
                      AND (:excludedRole IS NULL
                           OR ((a IS NULL OR ar.name <> :excludedRole)
                               AND (a IS NOT NULL OR cb IS NULL OR cbr.name <> :excludedRole)))
                      AND (:search IS NULL
                           OR LOWER(d.name) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(c.name) LIKE LOWER(CONCAT('%', :search, '%')))
                    """,
            countQuery = """
                    SELECT COUNT(d) FROM Deal d
                    LEFT JOIN d.company c
                    LEFT JOIN d.assignedTo a
                    LEFT JOIN a.role ar
                    LEFT JOIN d.createdBy cb
                    LEFT JOIN cb.role cbr
                    WHERE (:archived IS NULL OR d.isArchived = :archived)
                      AND (:stage IS NULL OR d.stage = :stage)
                      AND (:companyId IS NULL OR c.id = :companyId)
                      AND (:assignedToId IS NULL OR a.id = :assignedToId)
                      AND (:excludedRole IS NULL
                           OR ((a IS NULL OR ar.name <> :excludedRole)
                               AND (a IS NOT NULL OR cb IS NULL OR cbr.name <> :excludedRole)))
                      AND (:search IS NULL
                           OR LOWER(d.name) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(c.name) LIKE LOWER(CONCAT('%', :search, '%')))
                    """
    )
    Page<Deal> searchDealsWithExcludedRole(
            @Param("search") String search,
            @Param("stage") DealStage stage,
            @Param("companyId") Long companyId,
            @Param("assignedToId") Long assignedToId,
            @Param("archived") Boolean archived,
            @Param("excludedRole") RoleName excludedRole,
            Pageable pageable
    );

    default List<Object[]> aggregatePipelineByStage(Long assignedToId, boolean excludeSuperAdmin) {
        return aggregatePipelineByStageWithExcludedRole(
                assignedToId, excludeSuperAdmin ? RoleName.SUPER_ADMIN : null
        );
    }

    @Query("""
            SELECT d.stage, COUNT(d), COALESCE(SUM(d.amount), 0)
            FROM Deal d
            LEFT JOIN d.assignedTo a
            LEFT JOIN a.role ar
            LEFT JOIN d.createdBy cb
            LEFT JOIN cb.role cbr
            WHERE d.isArchived = false
              AND (:assignedToId IS NULL OR a.id = :assignedToId)
              AND (:excludedRole IS NULL
                   OR ((a IS NULL OR ar.name <> :excludedRole)
                       AND (a IS NOT NULL OR cb IS NULL OR cbr.name <> :excludedRole)))
            GROUP BY d.stage
            """)
    List<Object[]> aggregatePipelineByStageWithExcludedRole(
            @Param("assignedToId") Long assignedToId,
            @Param("excludedRole") RoleName excludedRole
    );
}