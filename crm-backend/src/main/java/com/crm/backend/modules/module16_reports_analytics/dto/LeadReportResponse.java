package com.crm.backend.modules.module16_reports_analytics.dto;

import lombok.Builder;
import lombok.Getter;

import java.time.LocalDate;
import java.util.List;

@Getter
@Builder
public class LeadReportResponse {

    private final LocalDate startDate;
    private final LocalDate endDate;
    private final long totalLeads;
    private final long newLeads;
    private final long contactedLeads;
    private final long qualifiedLeads;
    private final long convertedLeads;
    private final long lostLeads;
    private final double conversionRatePercent;
    private final List<ReportBreakdownItem> byStatus;
    private final List<ReportBreakdownItem> bySource;
}