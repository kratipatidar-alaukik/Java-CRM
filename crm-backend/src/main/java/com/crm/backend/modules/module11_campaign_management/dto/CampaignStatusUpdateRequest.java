package com.crm.backend.modules.module11_campaign_management.dto;

import com.crm.backend.modules.module11_campaign_management.entity.CampaignStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CampaignStatusUpdateRequest {

    @NotNull(message = "Campaign status is required")
    private CampaignStatus status;
}