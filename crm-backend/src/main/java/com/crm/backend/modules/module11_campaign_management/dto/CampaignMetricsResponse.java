package com.crm.backend.modules.module11_campaign_management.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class CampaignMetricsResponse {

    private final long totalMembers;
    private final long sentCount;
    private final long openedCount;
    private final long respondedCount;
    private final long convertedCount;
    private final double conversionRatePercent;
    private final double roiPercent;
}