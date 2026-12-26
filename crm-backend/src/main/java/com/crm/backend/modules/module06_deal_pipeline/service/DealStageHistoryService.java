package com.crm.backend.modules.module06_deal_pipeline.service;

import com.crm.backend.common.exception.CrmException;
import com.crm.backend.modules.module01_auth_user_management.entity.User;
import com.crm.backend.modules.module06_deal_pipeline.dto.DealStageHistoryResponse;
import com.crm.backend.modules.module06_deal_pipeline.entity.Deal;
import com.crm.backend.modules.module06_deal_pipeline.entity.DealStage;
import com.crm.backend.modules.module06_deal_pipeline.entity.DealStageHistory;
import com.crm.backend.modules.module06_deal_pipeline.mapper.DealMapper;
import com.crm.backend.modules.module06_deal_pipeline.repository.DealRepository;
import com.crm.backend.modules.module06_deal_pipeline.repository.DealStageHistoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class DealStageHistoryService {

    private final DealStageHistoryRepository historyRepository;
    private final DealRepository dealRepository;
    private final DealMapper dealMapper;

    @Transactional
    public void recordStageChange(
            Deal deal,
            DealStage fromStage,
            DealStage toStage,
            User changedBy,
            String notes
    ) {
        DealStageHistory history = DealStageHistory.create(deal, fromStage, toStage, changedBy, notes);
        historyRepository.save(history);
    }

    @Transactional(readOnly = true)
    public List<DealStageHistoryResponse> getStageHistory(Long dealId) {
        if (!dealRepository.existsById(dealId)) {
            throw CrmException.notFound("Deal not found with id: " + dealId);
        }
        return historyRepository.findByDealIdWithUserOrderByChangedAtDesc(dealId).stream()
                .map(dealMapper::toStageHistoryResponse)
                .toList();
    }
}