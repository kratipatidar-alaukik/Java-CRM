package com.crm.backend.modules.module02_dashboard.dto;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@Builder
public class KpiResponse {

    private final long totalLeads;
    private final long convertedLeads;
    private final double conversionRatePercent;
    private final long totalCompanies;
    private final long totalDeals;
    private final long wonDeals;
    private final BigDecimal wonRevenue;
    private final BigDecimal pipelineValue;
    private final BigDecimal totalInvoiced;
    private final BigDecimal collectedRevenue;
    private final long pendingTasks;
    private final long upcomingMeetings;
}