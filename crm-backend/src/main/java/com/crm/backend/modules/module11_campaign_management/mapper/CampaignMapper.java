package com.crm.backend.modules.module11_campaign_management.mapper;

import com.crm.backend.modules.module11_campaign_management.dto.CampaignMemberResponse;
import com.crm.backend.modules.module11_campaign_management.dto.CampaignMetricsResponse;
import com.crm.backend.modules.module11_campaign_management.dto.CampaignResponse;
import com.crm.backend.modules.module11_campaign_management.entity.Campaign;
import com.crm.backend.modules.module11_campaign_management.entity.CampaignMember;
import org.springframework.stereotype.Component;

@Component
public class CampaignMapper {

    public CampaignResponse toResponse(Campaign campaign, CampaignMetricsResponse metrics) {
        return CampaignResponse.builder()
                .id(campaign.getId())
                .name(campaign.getName())
                .description(campaign.getDescription())
                .campaignType(campaign.getCampaignType())
                .status(campaign.getStatus())
                .subjectLine(campaign.getSubjectLine())
                .contentBody(campaign.getContentBody())
                .startDate(campaign.getStartDate())
                .endDate(campaign.getEndDate())
                .budgetAmount(campaign.getBudgetAmount())
                .actualCost(campaign.getActualCost())
                .expectedRevenue(campaign.getExpectedRevenue())
                .ownerId(campaign.getOwner() != null ? campaign.getOwner().getId() : null)
                .ownerName(campaign.getOwner() != null ? campaign.getOwner().getFullName() : null)
                .createdById(campaign.getCreatedBy() != null ? campaign.getCreatedBy().getId() : null)
                .createdByName(campaign.getCreatedBy() != null ? campaign.getCreatedBy().getFullName() : null)
                .metrics(metrics)
                .createdAt(campaign.getCreatedAt())
                .updatedAt(campaign.getUpdatedAt())
                .build();
    }

    public CampaignMemberResponse toMemberResponse(CampaignMember member) {
        return CampaignMemberResponse.builder()
                .id(member.getId())
                .campaignId(member.getCampaign() != null ? member.getCampaign().getId() : null)
                .contactId(member.getContact() != null ? member.getContact().getId() : null)
                .contactName(member.getContact() != null ? member.getContact().getFullName() : null)
                .leadId(member.getLeadId())
                .recipientName(member.getRecipientName())
                .recipientEmail(member.getRecipientEmail())
                .recipientPhone(member.getRecipientPhone())
                .memberStatus(member.getMemberStatus())
                .sentAt(member.getSentAt())
                .respondedAt(member.getRespondedAt())
                .notes(member.getNotes())
                .createdAt(member.getCreatedAt())
                .updatedAt(member.getUpdatedAt())
                .build();
    }
}