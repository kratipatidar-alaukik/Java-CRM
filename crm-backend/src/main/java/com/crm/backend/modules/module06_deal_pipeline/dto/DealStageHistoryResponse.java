package com.crm.backend.modules.module06_deal_pipeline.dto;

import com.crm.backend.modules.module06_deal_pipeline.entity.DealStage;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
public class DealStageHistoryResponse {

    private final Long id;
    private final Long dealId;
    private final DealStage fromStage;
    private final DealStage toStage;
    private final Long changedById;
    private final String changedByName;
    private final String notes;
    private final Instant changedAt;
}