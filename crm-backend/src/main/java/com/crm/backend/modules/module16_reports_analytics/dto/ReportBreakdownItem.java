package com.crm.backend.modules.module16_reports_analytics.dto;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@Builder
public class ReportBreakdownItem {

    private final String label;
    private final long count;
    private final BigDecimal amount;
}