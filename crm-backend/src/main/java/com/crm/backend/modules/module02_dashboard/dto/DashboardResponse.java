package com.crm.backend.modules.module02_dashboard.dto;

import com.crm.backend.modules.module01_auth_user_management.entity.RoleName;
import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
public class DashboardResponse {

    private final RoleName role;
    private final String scopeLabel;
    private final KpiResponse kpis;
    private final ChartSeriesResponse leadsByStatus;
    private final ChartSeriesResponse leadsBySource;
    private final ChartSeriesResponse pipelineByStage;
    private final List<EmployeePerformanceResponse> topPerformers;
    private final List<RecentActivityResponse> recentActivities;
}