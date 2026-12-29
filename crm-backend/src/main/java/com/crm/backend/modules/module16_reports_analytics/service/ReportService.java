package com.crm.backend.modules.module16_reports_analytics.service;

import com.crm.backend.modules.module01_auth_user_management.entity.RoleName;
import com.crm.backend.modules.module03_lead_management.entity.LeadStatus;
import com.crm.backend.modules.module06_deal_pipeline.entity.DealStage;
import com.crm.backend.modules.module14_quotation_invoice.entity.InvoiceStatus;
import com.crm.backend.modules.module14_quotation_invoice.entity.QuotationStatus;
import com.crm.backend.modules.module16_reports_analytics.dto.BillingReportResponse;
import com.crm.backend.modules.module16_reports_analytics.dto.EmployeeReportResponse;
import com.crm.backend.modules.module16_reports_analytics.dto.LeadReportResponse;
import com.crm.backend.modules.module16_reports_analytics.dto.ReportBreakdownItem;
import com.crm.backend.modules.module16_reports_analytics.dto.SalesReportResponse;
import com.crm.backend.modules.module16_reports_analytics.query.ReportQueryService;
import com.crm.backend.security.principal.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ReportService {

    private final ReportQueryService reportQueryService;

    @Transactional(readOnly = true)
    public LeadReportResponse getLeadReport(
            LocalDate startDate,
            LocalDate endDate,
            Long userId,
            CustomUserDetails actor
    ) {
        Long scopedUserId = actor.getRoleName() == RoleName.EMPLOYEE ? actor.getId() : userId;
        Instant start = toStartInstant(startDate);
        Instant end = toEndInstant(endDate);

        List<ReportBreakdownItem> byStatus = reportQueryService.getLeadsByStatus(start, end, scopedUserId);
        List<ReportBreakdownItem> bySource = reportQueryService.getLeadsBySource(start, end, scopedUserId);

        long total = byStatus.stream().mapToLong(ReportBreakdownItem::getCount).sum();
        long newLeads = countForLabel(byStatus, LeadStatus.NEW.name());
        long contacted = countForLabel(byStatus, LeadStatus.CONTACTED.name());
        long qualified = countForLabel(byStatus, LeadStatus.QUALIFIED.name());
        long converted = countForLabel(byStatus, LeadStatus.CONVERTED.name());
        long lost = countForLabel(byStatus, LeadStatus.LOST.name());

        double conversionRate = total == 0 ? 0.0 : Math.round((converted * 10000.0) / total) / 100.0;

        return LeadReportResponse.builder()
                .startDate(startDate)
                .endDate(endDate)
                .totalLeads(total)
                .newLeads(newLeads)
                .contactedLeads(contacted)
                .qualifiedLeads(qualified)
                .convertedLeads(converted)
                .lostLeads(lost)
                .conversionRatePercent(conversionRate)
                .byStatus(byStatus)
                .bySource(bySource)
                .build();
    }

    @Transactional(readOnly = true)
    public SalesReportResponse getSalesReport(
            LocalDate startDate,
            LocalDate endDate,
            Long userId,
            CustomUserDetails actor
    ) {
        Long scopedUserId = actor.getRoleName() == RoleName.EMPLOYEE ? actor.getId() : userId;
        Instant start = toStartInstant(startDate);
        Instant end = toEndInstant(endDate);

        List<ReportBreakdownItem> byStage = reportQueryService.getDealsByStage(start, end, scopedUserId);

        long totalDeals = byStage.stream().mapToLong(ReportBreakdownItem::getCount).sum();
        long wonDeals = countForLabel(byStage, DealStage.WON.name());
        long lostDeals = countForLabel(byStage, DealStage.LOST.name());
        long openDeals = totalDeals - wonDeals - lostDeals;

        BigDecimal wonRevenue = amountForLabel(byStage, DealStage.WON.name());
        BigDecimal lostAmount = amountForLabel(byStage, DealStage.LOST.name());
        BigDecimal totalAll = byStage.stream()
                .map(ReportBreakdownItem::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal openPipeline = totalAll.subtract(wonRevenue).subtract(lostAmount);

        long closedDeals = wonDeals + lostDeals;
        double winRate = closedDeals == 0 ? 0.0 : Math.round((wonDeals * 10000.0) / closedDeals) / 100.0;

        BigDecimal avgWon = wonDeals == 0
                ? BigDecimal.ZERO
                : wonRevenue.divide(BigDecimal.valueOf(wonDeals), 2, RoundingMode.HALF_UP);

        return SalesReportResponse.builder()
                .startDate(startDate)
                .endDate(endDate)
                .totalDeals(totalDeals)
                .openDeals(openDeals)
                .wonDeals(wonDeals)
                .lostDeals(lostDeals)
                .winRatePercent(winRate)
                .openPipelineValue(openPipeline)
                .wonRevenue(wonRevenue)
                .averageWonDealSize(avgWon)
                .byStage(byStage)
                .build();
    }

    @Transactional(readOnly = true)
    public List<EmployeeReportResponse> getEmployeeReport(LocalDate startDate, LocalDate endDate) {
        return reportQueryService.getEmployeePerformance(toStartInstant(startDate), toEndInstant(endDate));
    }

    @Transactional(readOnly = true)
    public BillingReportResponse getBillingReport(LocalDate startDate, LocalDate endDate) {
        Instant start = toStartInstant(startDate);
        Instant end = toEndInstant(endDate);

        Object[] quotationSummary = reportQueryService.getBillingQuotationCounts(start, end);
        Object[] invoiceSummary = reportQueryService.getBillingInvoiceSummary(start, end);

        return BillingReportResponse.builder()
                .startDate(startDate)
                .endDate(endDate)
                .totalQuotations(toLong(quotationSummary, 0))
                .acceptedQuotations(toLong(quotationSummary, 1))
                .totalInvoices(toLong(invoiceSummary, 0))
                .paidInvoices(toLong(invoiceSummary, 1))
                .overdueInvoices(toLong(invoiceSummary, 2))
                .totalInvoicedAmount(toBigDecimal(invoiceSummary, 3))
                .totalCollectedAmount(toBigDecimal(invoiceSummary, 4))
                .totalOutstandingAmount(toBigDecimal(invoiceSummary, 5))
                .build();
    }

    private long toLong(Object[] row, int idx) {
        return row != null && row.length > idx && row[idx] instanceof Number num ? num.longValue() : 0L;
    }

    private BigDecimal toBigDecimal(Object[] row, int idx) {
        if (row == null || row.length <= idx || row[idx] == null) {
            return BigDecimal.ZERO;
        }
        return row[idx] instanceof BigDecimal bd ? bd : new BigDecimal(row[idx].toString());
    }

    private long countForLabel(List<ReportBreakdownItem> items, String label) {
        return items.stream()
                .filter(i -> label.equals(i.getLabel()))
                .mapToLong(ReportBreakdownItem::getCount)
                .sum();
    }

    private BigDecimal amountForLabel(List<ReportBreakdownItem> items, String label) {
        return items.stream()
                .filter(i -> label.equals(i.getLabel()))
                .map(ReportBreakdownItem::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private Instant toStartInstant(LocalDate date) {
        return date == null ? null : date.atStartOfDay(ZoneOffset.UTC).toInstant();
    }

    private Instant toEndInstant(LocalDate date) {
        return date == null ? null : date.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();
    }
}