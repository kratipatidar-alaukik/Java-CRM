package com.crm.backend.modules.module07_task_followup.mapper;

import com.crm.backend.modules.module07_task_followup.dto.followup.FollowUpResponse;
import com.crm.backend.modules.module07_task_followup.entity.FollowUp;
import org.springframework.stereotype.Component;

@Component
public class FollowUpMapper {

    public FollowUpResponse toResponse(FollowUp fu) {
        return FollowUpResponse.builder()
                .id(fu.getId())
                .type(fu.getType())
                .notes(fu.getNotes())
                .scheduledAt(fu.getScheduledAt())
                .completedAt(fu.getCompletedAt())
                .leadId(fu.getLeadId())
                .contactId(fu.getContact() != null ? fu.getContact().getId() : null)
                .contactName(fu.getContact() != null ? fu.getContact().getFullName() : null)
                .dealId(fu.getDealId())
                .assignedToId(fu.getAssignedTo() != null ? fu.getAssignedTo().getId() : null)
                .assignedToName(fu.getAssignedTo() != null ? fu.getAssignedTo().getFullName() : null)
                .createdById(fu.getCreatedBy() != null ? fu.getCreatedBy().getId() : null)
                .createdByName(fu.getCreatedBy() != null ? fu.getCreatedBy().getFullName() : null)
                .createdAt(fu.getCreatedAt())
                .updatedAt(fu.getUpdatedAt())
                .build();
    }
}