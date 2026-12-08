package com.crm.backend.modules.module06_deal_pipeline.mapper;

import com.crm.backend.modules.module06_deal_pipeline.dto.DealResponse;
import com.crm.backend.modules.module06_deal_pipeline.dto.DealStageHistoryResponse;
import com.crm.backend.modules.module06_deal_pipeline.entity.Deal;
import com.crm.backend.modules.module06_deal_pipeline.entity.DealStageHistory;
import org.springframework.stereotype.Component;

@Component
public class DealMapper {

    public DealResponse toResponse(Deal deal) {
        if (deal == null) {
            return null;
        }

        return DealResponse.builder()
                .id(deal.getId())
                .name(deal.getName())
                .companyId(deal.getCompany() != null ? deal.getCompany().getId() : null)
                .companyName(deal.getCompany() != null ? deal.getCompany().getName() : null)
                .contactId(deal.getContactId())
                .leadId(deal.getLead() != null ? deal.getLead().getId() : null)
                .assignedToId(deal.getAssignedTo() != null ? deal.getAssignedTo().getId() : null)
                .assignedToName(deal.getAssignedTo() != null ? deal.getAssignedTo().getFullName() : null)
                .createdById(deal.getCreatedBy() != null ? deal.getCreatedBy().getId() : null)
                .createdByName(deal.getCreatedBy() != null ? deal.getCreatedBy().getFullName() : null)
                .stage(deal.getStage())
                .amount(deal.getAmount())
                .probability(deal.getProbability())
                .expectedCloseDate(deal.getExpectedCloseDate())
                .closedAt(deal.getClosedAt())
                .lostReason(deal.getLostReason())
                .notes(deal.getNotes())
                .isArchived(deal.getIsArchived())
                .createdAt(deal.getCreatedAt())
                .updatedAt(deal.getUpdatedAt())
                .build();
    }

    public DealStageHistoryResponse toStageHistoryResponse(DealStageHistory history) {
        if (history == null) {
            return null;
        }

        return DealStageHistoryResponse.builder()
                .id(history.getId())
                .dealId(history.getDeal().getId())
                .fromStage(history.getFromStage())
                .toStage(history.getToStage())
                .changedById(history.getChangedBy().getId())
                .changedByName(history.getChangedBy().getFullName())
                .notes(history.getNotes())
                .changedAt(history.getChangedAt())
                .build();
    }
}