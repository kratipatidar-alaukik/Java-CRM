package com.crm.backend.modules.module03_lead_management.mapper;

import com.crm.backend.modules.module03_lead_management.dto.LeadSourceResponse;
import com.crm.backend.modules.module03_lead_management.entity.LeadSource;
import org.springframework.stereotype.Component;

@Component
public class LeadSourceMapper {

    public LeadSourceResponse toResponse(LeadSource source) {
        if (source == null) {
            return null;
        }
        return LeadSourceResponse.builder()
                .id(source.getId())
                .name(source.getName())
                .description(source.getDescription())
                .isActive(source.getIsActive())
                .build();
    }
}