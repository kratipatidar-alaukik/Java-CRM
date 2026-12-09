package com.crm.backend.modules.module11_campaign_management.dto;

import com.crm.backend.modules.module11_campaign_management.entity.CampaignStatus;
import com.crm.backend.modules.module11_campaign_management.entity.CampaignType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

@Getter
@Setter
public class UpdateCampaignRequest {

    @NotBlank(message = "Campaign name is required")
    @Size(max = 180, message = "Campaign name must not exceed 180 characters")
    private String name;

    @Size(max = 2000, message = "Description must not exceed 2000 characters")
    private String description;

    @NotNull(message = "Campaign type is required")
    private CampaignType campaignType;

    @NotNull(message = "Campaign status is required")
    private CampaignStatus status;

    @Size(max = 250, message = "Subject line must not exceed 250 characters")
    private String subjectLine;

    @Size(max = 4000, message = "Content body must not exceed 4000 characters")
    private String contentBody;

    private Instant startDate;

    private Instant endDate;

    @DecimalMin(value = "0.00", message = "Budget amount cannot be negative")
    private BigDecimal budgetAmount = BigDecimal.ZERO;

    @DecimalMin(value = "0.00", message = "Actual cost cannot be negative")
    private BigDecimal actualCost = BigDecimal.ZERO;

    @DecimalMin(value = "0.00", message = "Expected revenue cannot be negative")
    private BigDecimal expectedRevenue = BigDecimal.ZERO;

    private Long ownerId;
}