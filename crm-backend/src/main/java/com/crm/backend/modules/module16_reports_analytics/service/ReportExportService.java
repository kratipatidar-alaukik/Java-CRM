package com.crm.backend.modules.module16_reports_analytics.service;

import com.crm.backend.modules.module16_reports_analytics.dto.EmployeeReportResponse;
import com.crm.backend.modules.module16_reports_analytics.dto.LeadReportResponse;
import com.crm.backend.modules.module16_reports_analytics.dto.ReportBreakdownItem;
import com.crm.backend.modules.module16_reports_analytics.dto.SalesReportResponse;
import com.crm.backend.security.principal.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ReportExportService {

    private final ReportService reportService;

    public byte[] exportLeadReportCsv(LocalDate startDate, LocalDate endDate, Long userId, CustomUserDetails actor) {
        LeadReportResponse report = reportService.getLeadReport(startDate, endDate, userId, actor);
        StringBuilder sb = new StringBuilder();
        sb.append("Category,Label,Count\n");
        for (ReportBreakdownItem item : report.getByStatus()) {
            sb.append("Status,").append(csv(item.getLabel())).append(',').append(item.getCount()).append('\n');
        }
        for (ReportBreakdownItem item : report.getBySource()) {
            sb.append("Source,").append(csv(item.getLabel())).append(',').append(item.getCount()).append('\n');
        }
        sb.append("Summary,TotalLeads,").append(report.getTotalLeads()).append('\n');
        sb.append("Summary,ConvertedLeads,").append(report.getConvertedLeads()).append('\n');
        sb.append("Summary,ConversionRatePercent,").append(report.getConversionRatePercent()).append('\n');
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    public byte[] exportSalesReportCsv(LocalDate startDate, LocalDate endDate, Long userId, CustomUserDetails actor) {
        SalesReportResponse report = reportService.getSalesReport(startDate, endDate, userId, actor);
        StringBuilder sb = new StringBuilder();
        sb.append("Stage,DealCount,TotalAmount\n");
        for (ReportBreakdownItem item : report.getByStage()) {
            sb.append(csv(item.getLabel())).append(',')
              .append(item.getCount()).append(',')
              .append(item.getAmount()).append('\n');
        }
        sb.append("Summary_WonRevenue,").append(report.getWonDeals()).append(',').append(report.getWonRevenue()).append('\n');
        sb.append("Summary_OpenPipeline,").append(report.getOpenDeals()).append(',').append(report.getOpenPipelineValue()).append('\n');
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    public byte[] exportEmployeeReportCsv(LocalDate startDate, LocalDate endDate) {
        List<EmployeeReportResponse> rows = reportService.getEmployeeReport(startDate, endDate);
        StringBuilder sb = new StringBuilder();
        sb.append("UserId,FullName,Email,Role,LeadsAssigned,LeadsConverted,DealsAssigned,DealsWon,WonRevenue,InvoicesCreated\n");
        for (EmployeeReportResponse row : rows) {
            sb.append(row.getUserId()).append(',')
              .append(csv(row.getFullName())).append(',')
              .append(csv(row.getEmail())).append(',')
              .append(row.getRole()).append(',')
              .append(row.getLeadsAssigned()).append(',')
              .append(row.getLeadsConverted()).append(',')
              .append(row.getDealsAssigned()).append(',')
              .append(row.getDealsWon()).append(',')
              .append(row.getWonRevenue()).append(',')
              .append(row.getInvoicesCreated()).append('\n');
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    private String csv(String val) {
        if (val == null) {
            return "";
        }
        if (val.contains(",") || val.contains("\"") || val.contains("\n")) {
            return "\"" + val.replace("\"", "\"\"") + "\"";
        }
        return val;
    }
}