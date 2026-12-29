package com.crm.backend.modules.module06_deal_pipeline.repository;

import com.crm.backend.modules.module06_deal_pipeline.entity.DealStageHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DealStageHistoryRepository extends JpaRepository<DealStageHistory, Long> {

    @Query("""
            SELECT h FROM DealStageHistory h
            JOIN FETCH h.changedBy
            WHERE h.deal.id = :dealId
            ORDER BY h.changedAt DESC
            """)
    List<DealStageHistory> findByDealIdWithUserOrderByChangedAtDesc(@Param("dealId") Long dealId);
}