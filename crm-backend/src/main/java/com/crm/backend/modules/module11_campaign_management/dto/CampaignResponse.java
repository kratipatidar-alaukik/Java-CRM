package com.crm.backend.modules.module11_campaign_management.dto;

import com.crm.backend.modules.module11_campaign_management.entity.CampaignStatus;
import com.crm.backend.modules.module11_campaign_management.entity.CampaignType;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.Instant;

@Getter
@Builder
public class CampaignResponse {

    private final Long id;
    private final String name;
    private final String description;
    private final CampaignType campaignType;
    private final CampaignStatus status;
    private final String subjectLine;
    private final String contentBody;
    private final Instant startDate;
    private final Instant endDate;
    private final BigDecimal budgetAmount;
    private final BigDecimal actualCost;
    private final BigDecimal expectedRevenue;
    private final Long ownerId;
    private final String ownerName;
    private final Long createdById;
    private final String createdByName;
    private final CampaignMetricsResponse metrics;
    private final Instant createdAt;
    private final Instant updatedAt;
}