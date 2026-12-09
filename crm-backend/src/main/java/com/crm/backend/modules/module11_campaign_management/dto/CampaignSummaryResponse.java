package com.crm.backend.modules.module11_campaign_management.dto;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@Builder
public class CampaignSummaryResponse {

    private final long totalCampaigns;
    private final long activeCampaigns;
    private final long draftCampaigns;
    private final long completedCampaigns;
    private final BigDecimal totalBudget;
    private final BigDecimal totalExpectedRevenue;
}