package com.crm.backend.modules.module06_deal_pipeline.dto;

import com.crm.backend.modules.module06_deal_pipeline.entity.DealStage;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Getter
@Builder
public class DealResponse {

    private final Long id;
    private final String name;
    private final Long companyId;
    private final String companyName;
    private final Long contactId;
    private final Long leadId;
    private final Long assignedToId;
    private final String assignedToName;
    private final Long createdById;
    private final String createdByName;
    private final DealStage stage;
    private final BigDecimal amount;
    private final Integer probability;
    private final LocalDate expectedCloseDate;
    private final Instant closedAt;
    private final String lostReason;
    private final String notes;
    private final Boolean isArchived;
    private final Instant createdAt;
    private final Instant updatedAt;
}