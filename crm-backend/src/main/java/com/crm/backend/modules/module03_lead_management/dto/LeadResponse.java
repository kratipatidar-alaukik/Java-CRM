package com.crm.backend.modules.module03_lead_management.dto;

import com.crm.backend.modules.module03_lead_management.entity.LeadPriority;
import com.crm.backend.modules.module03_lead_management.entity.LeadStatus;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
public class LeadResponse {

    private final Long id;
    private final String firstName;
    private final String lastName;
    private final String fullName;
    private final String email;
    private final String phone;
    private final String companyName;
    private final String jobTitle;
    private final Long sourceId;
    private final String sourceName;
    private final LeadStatus status;
    private final LeadPriority priority;
    private final Long assignedToId;
    private final String assignedToName;
    private final Long createdById;
    private final String createdByName;
    private final String notes;
    private final Boolean isArchived;
    private final Long convertedCompanyId;
    private final String convertedCompanyName;
    private final Long convertedContactId;
    private final Long convertedDealId;
    private final Instant convertedAt;
    private final Instant createdAt;
    private final Instant updatedAt;
}