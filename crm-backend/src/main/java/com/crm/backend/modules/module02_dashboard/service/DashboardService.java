package com.crm.backend.modules.module02_dashboard.service;

import com.crm.backend.modules.module01_auth_user_management.entity.AuditLog;
import com.crm.backend.modules.module01_auth_user_management.entity.RoleName;
import com.crm.backend.modules.module01_auth_user_management.repository.AuditLogRepository;
import com.crm.backend.modules.module02_dashboard.dto.ChartSeriesResponse;
import com.crm.backend.modules.module02_dashboard.dto.DashboardResponse;
import com.crm.backend.modules.module02_dashboard.dto.EmployeePerformanceResponse;
import com.crm.backend.modules.module02_dashboard.dto.KpiResponse;
import com.crm.backend.modules.module02_dashboard.dto.RecentActivityResponse;
import com.crm.backend.modules.module02_dashboard.query.DealDashboardQuery;
import com.crm.backend.modules.module02_dashboard.query.LeadDashboardQuery;
import com.crm.backend.modules.module03_lead_management.entity.LeadStatus;
import com.crm.backend.modules.module05_company_management.repository.CompanyRepository;
import com.crm.backend.modules.module06_deal_pipeline.entity.DealStage;
import com.crm.backend.modules.module07_task_followup.entity.TaskStatus;
import com.crm.backend.modules.module07_task_followup.repository.TaskRepository;
import com.crm.backend.modules.module08_meeting_calendar.entity.MeetingStatus;
import com.crm.backend.modules.module08_meeting_calendar.repository.MeetingRepository;
import com.crm.backend.security.principal.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final LeadDashboardQuery leadDashboardQuery;
    private final DealDashboardQuery dealDashboardQuery;
    private final CompanyRepository companyRepository;
    private final AuditLogRepository auditLogRepository;
    private final TaskRepository taskRepository;
    private final MeetingRepository meetingRepository;

    @Transactional(readOnly = true)
    public DashboardResponse getDashboard(CustomUserDetails actor) {
        boolean isEmployee = actor.getRoleName() == RoleName.EMPLOYEE;
        Long scopedUserId = isEmployee ? actor.getId() : null;
        Long teamLeadScopeId = actor.getRoleName() == RoleName.TEAM_LEAD ? actor.getId() : null;

        ChartSeriesResponse leadsByStatus = leadDashboardQuery.getLeadsByStatus(scopedUserId);
        ChartSeriesResponse leadsBySource = leadDashboardQuery.getLeadsBySource(scopedUserId);
        ChartSeriesResponse pipelineByStage = dealDashboardQuery.getPipelineByStage(scopedUserId);

        long totalLeads = 0L;
        long convertedLeads = 0L;
        for (int i = 0; i < leadsByStatus.getLabels().size(); i++) {
            long count = leadsByStatus.getCounts().get(i);
            totalLeads += count;
            if (LeadStatus.CONVERTED.name().equals(leadsByStatus.getLabels().get(i))) {
                convertedLeads = count;
            }
        }
        double conversionRate = totalLeads == 0
                ? 0.0
                : Math.round((convertedLeads * 10000.0) / totalLeads) / 100.0;

        long totalDeals = 0L;
        long wonDeals = 0L;
        BigDecimal wonRevenue = BigDecimal.ZERO;
        BigDecimal pipelineValue = BigDecimal.ZERO;
        for (int i = 0; i < pipelineByStage.getLabels().size(); i++) {
            String stageLabel = pipelineByStage.getLabels().get(i);
            long count = pipelineByStage.getCounts().get(i);
            BigDecimal stageValue = pipelineByStage.getValues().get(i);
            totalDeals += count;
            if (DealStage.WON.name().equals(stageLabel)) {
                wonDeals = count;
                wonRevenue = stageValue;
            } else if (!DealStage.LOST.name().equals(stageLabel)) {
                pipelineValue = pipelineValue.add(stageValue);
            }
        }

        long totalCompanies = companyRepository.count();
        BigDecimal[] invoiceTotals = dealDashboardQuery.getInvoiceTotals(scopedUserId);
        BigDecimal totalInvoiced = invoiceTotals[0];
        BigDecimal collectedRevenue = invoiceTotals[1];

        long pendingTasks = taskRepository.searchTasks(
                null, TaskStatus.PENDING, null, null, null, null, null, scopedUserId, teamLeadScopeId, PageRequest.of(0, 1)
        ).getTotalElements();
        long upcomingMeetings = meetingRepository.searchMeetings(
                null, MeetingStatus.SCHEDULED, null, null, null, null, Instant.now(), null, scopedUserId, teamLeadScopeId, PageRequest.of(0, 1)
        ).getTotalElements();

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
                .pendingTasks(pendingTasks)
                .upcomingMeetings(upcomingMeetings)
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
                .leadsByStatus(leadsByStatus)
                .leadsBySource(leadsBySource)
                .pipelineByStage(pipelineByStage)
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