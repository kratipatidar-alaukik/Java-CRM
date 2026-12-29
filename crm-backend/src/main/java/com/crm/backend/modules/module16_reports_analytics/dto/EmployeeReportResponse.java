package com.crm.backend.modules.module16_reports_analytics.dto;

import com.crm.backend.modules.module01_auth_user_management.entity.RoleName;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@Builder
public class EmployeeReportResponse {

    private final Long userId;
    private final String fullName;
    private final String email;
    private final RoleName role;
    private final long leadsAssigned;
    private final long leadsConverted;
    private final long dealsAssigned;
    private final long dealsWon;
    private final BigDecimal wonRevenue;
    private final long invoicesCreated;
}