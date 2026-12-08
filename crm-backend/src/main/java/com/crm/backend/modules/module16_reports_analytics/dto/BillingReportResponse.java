package com.crm.backend.modules.module16_reports_analytics.dto;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Builder
public class BillingReportResponse {

    private final LocalDate startDate;
    private final LocalDate endDate;
    private final long totalQuotations;
    private final long acceptedQuotations;
    private final long totalInvoices;
    private final long paidInvoices;
    private final long overdueInvoices;
    private final BigDecimal totalInvoicedAmount;
    private final BigDecimal totalCollectedAmount;
    private final BigDecimal totalOutstandingAmount;
}
