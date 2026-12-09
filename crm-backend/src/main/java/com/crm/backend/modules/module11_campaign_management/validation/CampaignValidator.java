package com.crm.backend.modules.module11_campaign_management.validation;

import com.crm.backend.common.exception.CrmException;
import com.crm.backend.modules.module11_campaign_management.dto.AddCampaignMembersRequest;
import com.crm.backend.modules.module11_campaign_management.dto.ExternalRecipientRequest;
import com.crm.backend.modules.module11_campaign_management.entity.CampaignStatus;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;

@Component
public class CampaignValidator {

    public void validateDates(Instant startDate, Instant endDate) {
        if (startDate != null && endDate != null && endDate.isBefore(startDate)) {
            throw CrmException.badRequest("Campaign end date cannot be before start date");
        }
    }

    public void validateAmounts(BigDecimal budgetAmount, BigDecimal actualCost, BigDecimal expectedRevenue) {
        if (budgetAmount != null && budgetAmount.compareTo(BigDecimal.ZERO) < 0) {
            throw CrmException.badRequest("Budget amount cannot be negative");
        }
        if (actualCost != null && actualCost.compareTo(BigDecimal.ZERO) < 0) {
            throw CrmException.badRequest("Actual cost cannot be negative");
        }
        if (expectedRevenue != null && expectedRevenue.compareTo(BigDecimal.ZERO) < 0) {
            throw CrmException.badRequest("Expected revenue cannot be negative");
        }
    }

    public void validateStatusTransition(CampaignStatus current, CampaignStatus target) {
        if (current == target || target == null) {
            return;
        }
        if (current == CampaignStatus.CANCELLED
                && (target == CampaignStatus.ACTIVE || target == CampaignStatus.COMPLETED)) {
            throw CrmException.badRequest("Reset cancelled campaign to DRAFT before reactivating");
        }
    }

    public void validateMembersRequest(AddCampaignMembersRequest request) {
        boolean hasContacts = request.getContactIds() != null && !request.getContactIds().isEmpty();
        boolean hasExternal = request.getExternalRecipients() != null && !request.getExternalRecipients().isEmpty();

        if (!hasContacts && !hasExternal) {
            throw CrmException.badRequest("Provide at least one contactId or external recipient");
        }

        if (hasExternal) {
            for (ExternalRecipientRequest ext : request.getExternalRecipients()) {
                boolean hasEmail = ext.getRecipientEmail() != null && !ext.getRecipientEmail().isBlank();
                boolean hasPhone = ext.getRecipientPhone() != null && !ext.getRecipientPhone().isBlank();
                if (!hasEmail && !hasPhone && ext.getLeadId() == null) {
                    throw CrmException.badRequest("Each external recipient needs an email, phone, or leadId");
                }
            }
        }
    }
}