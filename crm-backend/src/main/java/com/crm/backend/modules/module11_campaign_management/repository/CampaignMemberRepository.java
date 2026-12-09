package com.crm.backend.modules.module11_campaign_management.repository;

import com.crm.backend.modules.module11_campaign_management.entity.CampaignMember;
import com.crm.backend.modules.module11_campaign_management.entity.CampaignMemberStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CampaignMemberRepository extends JpaRepository<CampaignMember, Long> {

    boolean existsByCampaignIdAndContactId(Long campaignId, Long contactId);

    Optional<CampaignMember> findByIdAndCampaignId(Long id, Long campaignId);

    List<CampaignMember> findByCampaignId(Long campaignId);

    @Query(
            value = """
                    SELECT cm FROM CampaignMember cm
                    LEFT JOIN FETCH cm.contact c
                    WHERE cm.campaign.id = :campaignId
                      AND (:status IS NULL OR cm.memberStatus = :status)
                    """,
            countQuery = """
                    SELECT COUNT(cm) FROM CampaignMember cm
                    WHERE cm.campaign.id = :campaignId
                      AND (:status IS NULL OR cm.memberStatus = :status)
                    """
    )
    Page<CampaignMember> findByCampaignIdFiltered(
            @Param("campaignId") Long campaignId,
            @Param("status") CampaignMemberStatus status,
            Pageable pageable
    );

    @Query("""
            SELECT
                COUNT(cm),
                SUM(CASE WHEN cm.memberStatus IN ('SENT', 'OPENED', 'CLICKED', 'RESPONDED', 'CONVERTED') THEN 1 ELSE 0 END),
                SUM(CASE WHEN cm.memberStatus IN ('OPENED', 'CLICKED', 'RESPONDED', 'CONVERTED') THEN 1 ELSE 0 END),
                SUM(CASE WHEN cm.memberStatus IN ('RESPONDED', 'CONVERTED') THEN 1 ELSE 0 END),
                SUM(CASE WHEN cm.memberStatus = 'CONVERTED' THEN 1 ELSE 0 END)
            FROM CampaignMember cm
            WHERE cm.campaign.id = :campaignId
            """)
    Object[] getCampaignFunnelMetrics(@Param("campaignId") Long campaignId);
}