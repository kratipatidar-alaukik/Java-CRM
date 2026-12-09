package com.crm.backend.modules.module11_campaign_management.dto;

import com.crm.backend.modules.module11_campaign_management.entity.CampaignMemberStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UpdateMemberStatusRequest {

    @NotNull(message = "Member status is required")
    private CampaignMemberStatus memberStatus;

    @Size(max = 500, message = "Notes must not exceed 500 characters")
    private String notes;
}