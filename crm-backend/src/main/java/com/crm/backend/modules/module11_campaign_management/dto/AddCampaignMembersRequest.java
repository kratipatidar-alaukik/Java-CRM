package com.crm.backend.modules.module11_campaign_management.dto;

import jakarta.validation.Valid;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class AddCampaignMembersRequest {

    private List<Long> contactIds;

    @Valid
    private List<ExternalRecipientRequest> externalRecipients;
}