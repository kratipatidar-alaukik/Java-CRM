package com.crm.backend.modules.module11_campaign_management.repository;

import com.crm.backend.modules.module11_campaign_management.entity.Campaign;
import com.crm.backend.modules.module11_campaign_management.entity.CampaignStatus;
import com.crm.backend.modules.module11_campaign_management.entity.CampaignType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CampaignRepository extends JpaRepository<Campaign, Long> {

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);

    @Query("""
            SELECT c FROM Campaign c
            JOIN FETCH c.owner o
            LEFT JOIN FETCH o.team
            LEFT JOIN FETCH o.manager
            JOIN FETCH c.createdBy
            WHERE c.id = :id
            """)
    Optional<Campaign> findByIdWithDetails(@Param("id") Long id);

    @Query(
            value = """
                    SELECT c FROM Campaign c
                    JOIN FETCH c.owner o
                    LEFT JOIN FETCH o.team tm
                    LEFT JOIN FETCH o.manager m
                    JOIN FETCH c.createdBy
                    WHERE (:status IS NULL OR c.status = :status)
                      AND (:campaignType IS NULL OR c.campaignType = :campaignType)
                      AND (:userScopeId IS NULL OR o.id = :userScopeId)
                      AND (:teamLeadScopeId IS NULL OR o.id = :teamLeadScopeId OR m.id = :teamLeadScopeId OR tm.teamLead.id = :teamLeadScopeId)
                      AND (:search IS NULL
                           OR LOWER(c.name) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(COALESCE(c.description, '')) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(COALESCE(c.subjectLine, '')) LIKE LOWER(CONCAT('%', :search, '%')))
                    """,
            countQuery = """
                    SELECT COUNT(c) FROM Campaign c
                    JOIN c.owner o
                    LEFT JOIN o.team tm
                    LEFT JOIN o.manager m
                    WHERE (:status IS NULL OR c.status = :status)
                      AND (:campaignType IS NULL OR c.campaignType = :campaignType)
                      AND (:userScopeId IS NULL OR o.id = :userScopeId)
                      AND (:teamLeadScopeId IS NULL OR o.id = :teamLeadScopeId OR m.id = :teamLeadScopeId OR tm.teamLead.id = :teamLeadScopeId)
                      AND (:search IS NULL
                           OR LOWER(c.name) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(COALESCE(c.description, '')) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(COALESCE(c.subjectLine, '')) LIKE LOWER(CONCAT('%', :search, '%')))
                    """
    )
    Page<Campaign> searchCampaigns(
            @Param("search") String search,
            @Param("status") CampaignStatus status,
            @Param("campaignType") CampaignType campaignType,
            @Param("userScopeId") Long userScopeId,
            @Param("teamLeadScopeId") Long teamLeadScopeId,
            Pageable pageable
    );

    @Query("""
            SELECT
                COUNT(c),
                SUM(CASE WHEN c.status = 'ACTIVE' THEN 1 ELSE 0 END),
                SUM(CASE WHEN c.status = 'DRAFT' THEN 1 ELSE 0 END),
                SUM(CASE WHEN c.status = 'COMPLETED' THEN 1 ELSE 0 END),
                COALESCE(SUM(c.budgetAmount), 0),
                COALESCE(SUM(c.expectedRevenue), 0)
            FROM Campaign c
            JOIN c.owner o
            LEFT JOIN o.team tm
            LEFT JOIN o.manager m
            WHERE (:userScopeId IS NULL OR o.id = :userScopeId)
              AND (:teamLeadScopeId IS NULL OR o.id = :teamLeadScopeId OR m.id = :teamLeadScopeId OR tm.teamLead.id = :teamLeadScopeId)
            """)
    Object[] getSummaryCounts(
            @Param("userScopeId") Long userScopeId,
            @Param("teamLeadScopeId") Long teamLeadScopeId
    );
}