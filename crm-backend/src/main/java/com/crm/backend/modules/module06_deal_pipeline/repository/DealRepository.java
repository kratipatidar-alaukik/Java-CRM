package com.crm.backend.modules.module06_deal_pipeline.repository;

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

    @Query(
            value = """
                    SELECT d FROM Deal d
                    LEFT JOIN FETCH d.company c
                    LEFT JOIN FETCH d.lead l
                    LEFT JOIN FETCH d.assignedTo a
                    LEFT JOIN FETCH d.createdBy cb
                    WHERE (:archived IS NULL OR d.isArchived = :archived)
                      AND (:stage IS NULL OR d.stage = :stage)
                      AND (:companyId IS NULL OR c.id = :companyId)
                      AND (:assignedToId IS NULL OR a.id = :assignedToId)
                      AND (:search IS NULL
                           OR LOWER(d.name) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(c.name) LIKE LOWER(CONCAT('%', :search, '%')))
                    """,
            countQuery = """
                    SELECT COUNT(d) FROM Deal d
                    LEFT JOIN d.company c
                    LEFT JOIN d.assignedTo a
                    WHERE (:archived IS NULL OR d.isArchived = :archived)
                      AND (:stage IS NULL OR d.stage = :stage)
                      AND (:companyId IS NULL OR c.id = :companyId)
                      AND (:assignedToId IS NULL OR a.id = :assignedToId)
                      AND (:search IS NULL
                           OR LOWER(d.name) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(c.name) LIKE LOWER(CONCAT('%', :search, '%')))
                    """
    )
    Page<Deal> searchDeals(
            @Param("search") String search,
            @Param("stage") DealStage stage,
            @Param("companyId") Long companyId,
            @Param("assignedToId") Long assignedToId,
            @Param("archived") Boolean archived,
            Pageable pageable
    );

    @Query("""
            SELECT d.stage, COUNT(d), COALESCE(SUM(d.amount), 0)
            FROM Deal d
            WHERE d.isArchived = false
              AND (:assignedToId IS NULL OR d.assignedTo.id = :assignedToId)
            GROUP BY d.stage
            """)
    List<Object[]> aggregatePipelineByStage(@Param("assignedToId") Long assignedToId);
}