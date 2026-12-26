package com.crm.backend.modules.module02_dashboard.dto;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Builder
public class ChartSeriesResponse {

    private final List<String> labels;
    private final List<Long> counts;
    private final List<BigDecimal> values;
}