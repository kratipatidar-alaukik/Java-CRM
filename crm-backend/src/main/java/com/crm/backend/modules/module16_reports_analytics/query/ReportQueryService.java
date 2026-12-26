package com.crm.backend.modules.module16_reports_analytics.query;

import com.crm.backend.modules.module01_auth_user_management.entity.RoleName;
import com.crm.backend.modules.module03_lead_management.entity.LeadStatus;
import com.crm.backend.modules.module06_deal_pipeline.entity.DealStage;
import com.crm.backend.modules.module14_quotation_invoice.entity.InvoiceStatus;
import com.crm.backend.modules.module14_quotation_invoice.entity.QuotationStatus;
import com.crm.backend.modules.module16_reports_analytics.dto.EmployeeReportResponse;
import com.crm.backend.modules.module16_reports_analytics.dto.ReportBreakdownItem;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Component
public class ReportQueryService {

    @PersistenceContext
    private EntityManager entityManager;

    public List<ReportBreakdownItem> getLeadsByStatus(Instant start, Instant end, Long userId) {
        List<Object[]> rows = entityManager.createQuery("""
                SELECT l.status, COUNT(l) FROM Lead l
                WHERE l.isArchived = false
                  AND (:userId IS NULL OR l.assignedTo.id = :userId)
                  AND (:start IS NULL OR l.createdAt >= :start)
                  AND (:end IS NULL OR l.createdAt < :end)
                GROUP BY l.status
                """, Object[].class)
                .setParameter("userId", userId)
                .setParameter("start", start)
                .setParameter("end", end)
                .getResultList();

        List<ReportBreakdownItem> items = new ArrayList<>();
        for (Object[] row : rows) {
            LeadStatus status = (LeadStatus) row[0];
            items.add(ReportBreakdownItem.builder()
                    .label(status.name())
                    .count(((Number) row[1]).longValue())
                    .amount(BigDecimal.ZERO)
                    .build());
        }
        return items;
    }

    public List<ReportBreakdownItem> getLeadsBySource(Instant start, Instant end, Long userId) {
        List<Object[]> rows = entityManager.createQuery("""
                SELECT COALESCE(s.name, 'Unassigned'), COUNT(l) FROM Lead l
                LEFT JOIN l.source s
                WHERE l.isArchived = false
                  AND (:userId IS NULL OR l.assignedTo.id = :userId)
                  AND (:start IS NULL OR l.createdAt >= :start)
                  AND (:end IS NULL OR l.createdAt < :end)
                GROUP BY s.name
                ORDER BY COUNT(l) DESC
                """, Object[].class)
                .setParameter("userId", userId)
                .setParameter("start", start)
                .setParameter("end", end)
                .getResultList();

        List<ReportBreakdownItem> items = new ArrayList<>();
        for (Object[] row : rows) {
            items.add(ReportBreakdownItem.builder()
                    .label((String) row[0])
                    .count(((Number) row[1]).longValue())
                    .amount(BigDecimal.ZERO)
                    .build());
        }
        return items;
    }

    public List<ReportBreakdownItem> getDealsByStage(Instant start, Instant end, Long userId) {
        List<Object[]> rows = entityManager.createQuery("""
                SELECT d.stage, COUNT(d), COALESCE(SUM(d.amount), 0) FROM Deal d
                WHERE d.isArchived = false
                  AND (:userId IS NULL OR d.assignedTo.id = :userId)
                  AND (:start IS NULL OR d.createdAt >= :start)
                  AND (:end IS NULL OR d.createdAt < :end)
                GROUP BY d.stage
                """, Object[].class)
                .setParameter("userId", userId)
                .setParameter("start", start)
                .setParameter("end", end)
                .getResultList();

        List<ReportBreakdownItem> items = new ArrayList<>();
        for (Object[] row : rows) {
            DealStage stage = (DealStage) row[0];
            items.add(ReportBreakdownItem.builder()
                    .label(stage.name())
                    .count(((Number) row[1]).longValue())
                    .amount((BigDecimal) row[2])
                    .build());
        }
        return items;
    }

    public long countQuotations(Instant start, Instant end, QuotationStatus status) {
        return entityManager.createQuery("""
                SELECT COUNT(q) FROM Quotation q
                WHERE (:status IS NULL OR q.status = :status)
                  AND (:start IS NULL OR q.createdAt >= :start)
                  AND (:end IS NULL OR q.createdAt < :end)
                """, Long.class)
                .setParameter("status", status)
                .setParameter("start", start)
                .setParameter("end", end)
                .getSingleResult();
    }

    public long countInvoices(Instant start, Instant end, InvoiceStatus status) {
        return entityManager.createQuery("""
                SELECT COUNT(i) FROM Invoice i
                WHERE (:status IS NULL OR i.status = :status)
                  AND (:start IS NULL OR i.createdAt >= :start)
                  AND (:end IS NULL OR i.createdAt < :end)
                """, Long.class)
                .setParameter("status", status)
                .setParameter("start", start)
                .setParameter("end", end)
                .getSingleResult();
    }

    public Object[] sumInvoiceFinancials(Instant start, Instant end) {
        return entityManager.createQuery("""
                SELECT COALESCE(SUM(i.totalAmount), 0),
                       COALESCE(SUM(i.amountPaid), 0),
                       COALESCE(SUM(i.amountDue), 0)
                FROM Invoice i
                WHERE i.status <> :cancelled
                  AND (:start IS NULL OR i.createdAt >= :start)
                  AND (:end IS NULL OR i.createdAt < :end)
                """, Object[].class)
                .setParameter("cancelled", InvoiceStatus.CANCELLED)
                .setParameter("start", start)
                .setParameter("end", end)
                .getSingleResult();
    }

    public List<EmployeeReportResponse> getEmployeePerformance(Instant start, Instant end) {
        List<Object[]> users = entityManager.createQuery("""
                SELECT u.id, CONCAT(u.firstName, ' ', u.lastName), u.email, u.role.name
                FROM User u
                WHERE u.isActive = true
                  AND u.role.name <> :superAdmin
                ORDER BY u.firstName ASC
                """, Object[].class)
                .setParameter("superAdmin", RoleName.SUPER_ADMIN)
                .getResultList();

        List<EmployeeReportResponse> result = new ArrayList<>();
        for (Object[] u : users) {
            Long uid = (Long) u[0];

            long leadsAssigned = entityManager.createQuery("""
                    SELECT COUNT(l) FROM Lead l
                    WHERE l.isArchived = false AND l.assignedTo.id = :uid
                      AND (:start IS NULL OR l.createdAt >= :start)
                      AND (:end IS NULL OR l.createdAt < :end)
                    """, Long.class)
                    .setParameter("uid", uid)
                    .setParameter("start", start)
                    .setParameter("end", end)
                    .getSingleResult();

            long leadsConverted = entityManager.createQuery("""
                    SELECT COUNT(l) FROM Lead l
                    WHERE l.isArchived = false AND l.assignedTo.id = :uid AND l.status = :converted
                      AND (:start IS NULL OR l.createdAt >= :start)
                      AND (:end IS NULL OR l.createdAt < :end)
                    """, Long.class)
                    .setParameter("uid", uid)
                    .setParameter("converted", LeadStatus.CONVERTED)
                    .setParameter("start", start)
                    .setParameter("end", end)
                    .getSingleResult();

            long dealsAssigned = entityManager.createQuery("""
                    SELECT COUNT(d) FROM Deal d
                    WHERE d.isArchived = false AND d.assignedTo.id = :uid
                      AND (:start IS NULL OR d.createdAt >= :start)
                      AND (:end IS NULL OR d.createdAt < :end)
                    """, Long.class)
                    .setParameter("uid", uid)
                    .setParameter("start", start)
                    .setParameter("end", end)
                    .getSingleResult();

            long dealsWon = entityManager.createQuery("""
                    SELECT COUNT(d) FROM Deal d
                    WHERE d.isArchived = false AND d.assignedTo.id = :uid AND d.stage = :won
                      AND (:start IS NULL OR d.createdAt >= :start)
                      AND (:end IS NULL OR d.createdAt < :end)
                    """, Long.class)
                    .setParameter("uid", uid)
                    .setParameter("won", DealStage.WON)
                    .setParameter("start", start)
                    .setParameter("end", end)
                    .getSingleResult();

            BigDecimal wonRevenue = entityManager.createQuery("""
                    SELECT COALESCE(SUM(d.amount), 0) FROM Deal d
                    WHERE d.isArchived = false AND d.assignedTo.id = :uid AND d.stage = :won
                      AND (:start IS NULL OR d.createdAt >= :start)
                      AND (:end IS NULL OR d.createdAt < :end)
                    """, BigDecimal.class)
                    .setParameter("uid", uid)
                    .setParameter("won", DealStage.WON)
                    .setParameter("start", start)
                    .setParameter("end", end)
                    .getSingleResult();

            long invoicesCreated = entityManager.createQuery("""
                    SELECT COUNT(i) FROM Invoice i
                    WHERE i.createdBy.id = :uid
                      AND (:start IS NULL OR i.createdAt >= :start)
                      AND (:end IS NULL OR i.createdAt < :end)
                    """, Long.class)
                    .setParameter("uid", uid)
                    .setParameter("start", start)
                    .setParameter("end", end)
                    .getSingleResult();

            result.add(EmployeeReportResponse.builder()
                    .userId(uid)
                    .fullName((String) u[1])
                    .email((String) u[2])
                    .role((RoleName) u[3])
                    .leadsAssigned(leadsAssigned)
                    .leadsConverted(leadsConverted)
                    .dealsAssigned(dealsAssigned)
                    .dealsWon(dealsWon)
                    .wonRevenue(wonRevenue)
                    .invoicesCreated(invoicesCreated)
                    .build());
        }
        return result;
    }
}