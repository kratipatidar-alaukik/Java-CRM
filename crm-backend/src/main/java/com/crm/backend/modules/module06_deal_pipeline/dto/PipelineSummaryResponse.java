package com.crm.backend.modules.module06_deal_pipeline.dto;

import com.crm.backend.modules.module06_deal_pipeline.entity.DealStage;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@Builder
public class PipelineSummaryResponse {

    private final DealStage stage;
    private final long dealCount;
    private final BigDecimal totalValue;
}