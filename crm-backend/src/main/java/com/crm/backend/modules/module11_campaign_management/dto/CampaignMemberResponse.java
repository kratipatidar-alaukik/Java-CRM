package com.crm.backend.modules.module11_campaign_management.dto;

import com.crm.backend.modules.module11_campaign_management.entity.CampaignMemberStatus;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
public class CampaignMemberResponse {

    private final Long id;
    private final Long campaignId;
    private final Long contactId;
    private final String contactName;
    private final Long leadId;
    private final String recipientName;
    private final String recipientEmail;
    private final String recipientPhone;
    private final CampaignMemberStatus memberStatus;
    private final Instant sentAt;
    private final Instant respondedAt;
    private final String notes;
    private final Instant createdAt;
    private final Instant updatedAt;
}