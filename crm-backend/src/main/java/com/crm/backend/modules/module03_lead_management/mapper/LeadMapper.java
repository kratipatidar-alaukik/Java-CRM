package com.crm.backend.modules.module03_lead_management.mapper;

import com.crm.backend.modules.module03_lead_management.dto.LeadAssignmentHistoryResponse;
import com.crm.backend.modules.module03_lead_management.dto.LeadResponse;
import com.crm.backend.modules.module03_lead_management.entity.Lead;
import com.crm.backend.modules.module03_lead_management.entity.LeadAssignmentHistory;
import org.springframework.stereotype.Component;

@Component
public class LeadMapper {

    public LeadResponse toResponse(Lead lead) {
        if (lead == null) {
            return null;
        }

        return LeadResponse.builder()
                .id(lead.getId())
                .firstName(lead.getFirstName())
                .lastName(lead.getLastName())
                .fullName(lead.getFullName())
                .email(lead.getEmail())
                .phone(lead.getPhone())
                .companyName(lead.getCompanyName())
                .jobTitle(lead.getJobTitle())
                .sourceId(lead.getSource() != null ? lead.getSource().getId() : null)
                .sourceName(lead.getSource() != null ? lead.getSource().getName() : null)
                .status(lead.getStatus())
                .priority(lead.getPriority())
                .assignedToId(lead.getAssignedTo() != null ? lead.getAssignedTo().getId() : null)
                .assignedToName(lead.getAssignedTo() != null ? lead.getAssignedTo().getFullName() : null)
                .createdById(lead.getCreatedBy() != null ? lead.getCreatedBy().getId() : null)
                .createdByName(lead.getCreatedBy() != null ? lead.getCreatedBy().getFullName() : null)
                .notes(lead.getNotes())
                .isArchived(lead.getIsArchived())
                .convertedCompanyId(lead.getConvertedCompany() != null ? lead.getConvertedCompany().getId() : null)
                .convertedCompanyName(lead.getConvertedCompany() != null ? lead.getConvertedCompany().getName() : null)
                .convertedContactId(lead.getConvertedContactId())
                .convertedDealId(lead.getConvertedDealId())
                .convertedAt(lead.getConvertedAt())
                .createdAt(lead.getCreatedAt())
                .updatedAt(lead.getUpdatedAt())
                .build();
    }

    public LeadAssignmentHistoryResponse toAssignmentHistoryResponse(LeadAssignmentHistory history) {
        if (history == null) {
            return null;
        }

        return LeadAssignmentHistoryResponse.builder()
                .id(history.getId())
                .leadId(history.getLead().getId())
                .fromUserId(history.getFromUser() != null ? history.getFromUser().getId() : null)
                .fromUserName(history.getFromUser() != null ? history.getFromUser().getFullName() : null)
                .toUserId(history.getToUser().getId())
                .toUserName(history.getToUser().getFullName())
                .assignedById(history.getAssignedBy().getId())
                .assignedByName(history.getAssignedBy().getFullName())
                .reason(history.getReason())
                .assignedAt(history.getAssignedAt())
                .build();
    }
}