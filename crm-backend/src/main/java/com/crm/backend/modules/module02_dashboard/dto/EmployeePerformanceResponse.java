package com.crm.backend.modules.module02_dashboard.dto;

import com.crm.backend.modules.module01_auth_user_management.entity.RoleName;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@Builder
public class EmployeePerformanceResponse {

    private final Long userId;
    private final String fullName;
    private final RoleName role;
    private final long leadsHandled;
    private final long convertedLeads;
    private final long dealsWon;
    private final BigDecimal wonRevenue;
}