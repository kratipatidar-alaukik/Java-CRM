package com.crm.backend.modules.module16_reports_analytics.controller;

import com.crm.backend.common.dto.ApiResponse;
import com.crm.backend.modules.module16_reports_analytics.dto.BillingReportResponse;
import com.crm.backend.modules.module16_reports_analytics.dto.EmployeeReportResponse;
import com.crm.backend.modules.module16_reports_analytics.dto.LeadReportResponse;
import com.crm.backend.modules.module16_reports_analytics.dto.SalesReportResponse;
import com.crm.backend.modules.module16_reports_analytics.service.ReportExportService;
import com.crm.backend.modules.module16_reports_analytics.service.ReportService;
import com.crm.backend.security.principal.CustomUserDetails;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/reports")
@RequiredArgsConstructor
@Tag(name = "Reports & Analytics", description = "Lead, sales, billing, employee performance reports and CSV exports")
public class ReportController {

    private final ReportService reportService;
    private final ReportExportService reportExportService;

    @GetMapping("/leads")
    @Operation(summary = "Get lead generation and conversion report")
    public ResponseEntity<ApiResponse<LeadReportResponse>> getLeadReport(
            @RequestParam(required = false) LocalDate startDate,
            @RequestParam(required = false) LocalDate endDate,
            @RequestParam(required = false) Long userId,
            @AuthenticationPrincipal CustomUserDetails currentUser
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                reportService.getLeadReport(startDate, endDate, userId, currentUser)
        ));
    }

    @GetMapping("/sales")
    @Operation(summary = "Get sales pipeline, win rate, and revenue report")
    public ResponseEntity<ApiResponse<SalesReportResponse>> getSalesReport(
            @RequestParam(required = false) LocalDate startDate,
            @RequestParam(required = false) LocalDate endDate,
            @RequestParam(required = false) Long userId,
            @AuthenticationPrincipal CustomUserDetails currentUser
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                reportService.getSalesReport(startDate, endDate, userId, currentUser)
        ));
    }

    @GetMapping("/employees")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'TEAM_LEAD')")
    @Operation(summary = "Get per-employee performance report")
    public ResponseEntity<ApiResponse<List<EmployeeReportResponse>>> getEmployeeReport(
            @RequestParam(required = false) LocalDate startDate,
            @RequestParam(required = false) LocalDate endDate
    ) {
        return ResponseEntity.ok(ApiResponse.ok(reportService.getEmployeeReport(startDate, endDate)));
    }

    @GetMapping("/billing")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    @Operation(summary = "Get quotation and invoice billing report")
    public ResponseEntity<ApiResponse<BillingReportResponse>> getBillingReport(
            @RequestParam(required = false) LocalDate startDate,
            @RequestParam(required = false) LocalDate endDate
    ) {
        return ResponseEntity.ok(ApiResponse.ok(reportService.getBillingReport(startDate, endDate)));
    }

    @GetMapping("/leads/export")
    @Operation(summary = "Export lead report to CSV")
    public ResponseEntity<byte[]> exportLeadReport(
            @RequestParam(required = false) LocalDate startDate,
            @RequestParam(required = false) LocalDate endDate,
            @RequestParam(required = false) Long userId,
            @AuthenticationPrincipal CustomUserDetails currentUser
    ) {
        return csvResponse(
                reportExportService.exportLeadReportCsv(startDate, endDate, userId, currentUser),
                "lead-report.csv"
        );
    }

    @GetMapping("/sales/export")
    @Operation(summary = "Export sales report to CSV")
    public ResponseEntity<byte[]> exportSalesReport(
            @RequestParam(required = false) LocalDate startDate,
            @RequestParam(required = false) LocalDate endDate,
            @RequestParam(required = false) Long userId,
            @AuthenticationPrincipal CustomUserDetails currentUser
    ) {
        return csvResponse(
                reportExportService.exportSalesReportCsv(startDate, endDate, userId, currentUser),
                "sales-report.csv"
        );
    }

    @GetMapping("/employees/export")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'TEAM_LEAD')")
    @Operation(summary = "Export employee performance report to CSV")
    public ResponseEntity<byte[]> exportEmployeeReport(
            @RequestParam(required = false) LocalDate startDate,
            @RequestParam(required = false) LocalDate endDate
    ) {
        return csvResponse(
                reportExportService.exportEmployeeReportCsv(startDate, endDate),
                "employee-performance-report.csv"
        );
    }

    private ResponseEntity<byte[]> csvResponse(byte[] bytes, String filename) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(bytes);
    }
}