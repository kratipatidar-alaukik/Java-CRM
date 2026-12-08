package com.crm.backend.modules.module02_dashboard.service;

import com.crm.backend.modules.module01_auth_user_management.entity.AuditLog;
import com.crm.backend.modules.module01_auth_user_management.entity.RoleName;
import com.crm.backend.modules.module01_auth_user_management.repository.AuditLogRepository;
import com.crm.backend.modules.module02_dashboard.dto.DashboardResponse;
import com.crm.backend.modules.module02_dashboard.dto.EmployeePerformanceResponse;
import com.crm.backend.modules.module02_dashboard.dto.KpiResponse;
import com.crm.backend.modules.module02_dashboard.dto.RecentActivityResponse;
import com.crm.backend.modules.module02_dashboard.query.DealDashboardQuery;
import com.crm.backend.modules.module02_dashboard.query.LeadDashboardQuery;
import com.crm.backend.modules.module05_company_management.repository.CompanyRepository;
import com.crm.backend.security.principal.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final LeadDashboardQuery leadDashboardQuery;
    private final DealDashboardQuery dealDashboardQuery;
    private final CompanyRepository companyRepository;
    private final AuditLogRepository auditLogRepository;

    @Transactional(readOnly = true)
    public DashboardResponse getDashboard(CustomUserDetails actor) {
        boolean isEmployee = actor.getRoleName() == RoleName.EMPLOYEE;
        Long scopedUserId = isEmployee ? actor.getId() : null;

        long totalLeads = leadDashboardQuery.countTotalLeads(scopedUserId);
        long convertedLeads = leadDashboardQuery.countConvertedLeads(scopedUserId);
        double conversionRate = totalLeads == 0
                ? 0.0
                : Math.round((convertedLeads * 10000.0) / totalLeads) / 100.0;

        long totalCompanies = companyRepository.count();
        long totalDeals = dealDashboardQuery.countTotalDeals(scopedUserId);
        long wonDeals = dealDashboardQuery.countWonDeals(scopedUserId);
        BigDecimal wonRevenue = dealDashboardQuery.sumWonRevenue(scopedUserId);
        BigDecimal pipelineValue = dealDashboardQuery.sumOpenPipelineValue(scopedUserId);
        BigDecimal totalInvoiced = dealDashboardQuery.sumTotalInvoiced(scopedUserId);
        BigDecimal collectedRevenue = dealDashboardQuery.sumCollectedRevenue(scopedUserId);

        KpiResponse kpis = KpiResponse.builder()
                .totalLeads(totalLeads)
                .convertedLeads(convertedLeads)
                .conversionRatePercent(conversionRate)
                .totalCompanies(totalCompanies)
                .totalDeals(totalDeals)
                .wonDeals(wonDeals)
                .wonRevenue(wonRevenue)
                .pipelineValue(pipelineValue)
                .totalInvoiced(totalInvoiced)
                .collectedRevenue(collectedRevenue)
                // Hooks for Developer B's Modules 7 & 8 once merged
                .pendingTasks(0L)
                .upcomingMeetings(0L)
                .build();

        List<EmployeePerformanceResponse> topPerformers = isEmployee
                ? List.of()
                : dealDashboardQuery.getTopPerformers(5);

        List<RecentActivityResponse> recentActivities = auditLogRepository
                .searchAuditLogs(
                        scopedUserId,
                        null,
                        null,
                        null,
                        PageRequest.of(0, 10, Sort.by("createdAt").descending())
                )
                .getContent()
                .stream()
                .map(this::toRecentActivity)
                .toList();

        return DashboardResponse.builder()
                .role(actor.getRoleName())
                .scopeLabel(resolveScopeLabel(actor.getRoleName()))
                .kpis(kpis)
                .leadsByStatus(leadDashboardQuery.getLeadsByStatus(scopedUserId))
                .leadsBySource(leadDashboardQuery.getLeadsBySource(scopedUserId))
                .pipelineByStage(dealDashboardQuery.getPipelineByStage(scopedUserId))
                .topPerformers(topPerformers)
                .recentActivities(recentActivities)
                .build();
    }

    private RecentActivityResponse toRecentActivity(AuditLog log) {
        return RecentActivityResponse.builder()
                .id(log.getId())
                .actorName(log.getActor() != null ? log.getActor().getFullName() : "SYSTEM")
                .action(log.getAction())
                .entityType(log.getEntityType())
                .entityId(log.getEntityId())
                .createdAt(log.getCreatedAt())
                .build();
    }

    private String resolveScopeLabel(RoleName role) {
        return switch (role) {
            case SUPER_ADMIN -> "Company-Wide Overview";
            case ADMIN -> "Organization & Teams Overview";
            case TEAM_LEAD -> "Team Overview";
            case EMPLOYEE -> "My Personal Performance";
        };
    }
}