package com.crm.backend.modules.module16_reports_analytics.dto;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Getter
@Builder
public class SalesReportResponse {

    private final LocalDate startDate;
    private final LocalDate endDate;
    private final long totalDeals;
    private final long openDeals;
    private final long wonDeals;
    private final long lostDeals;
    private final double winRatePercent;
    private final BigDecimal openPipelineValue;
    private final BigDecimal wonRevenue;
    private final BigDecimal averageWonDealSize;
    private final List<ReportBreakdownItem> byStage;
}