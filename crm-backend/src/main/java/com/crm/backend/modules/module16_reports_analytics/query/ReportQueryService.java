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
import java.util.HashMap;
import java.util.List;
import java.util.Map;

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

    public Object[] getBillingQuotationCounts(Instant start, Instant end) {
        return entityManager.createQuery("""
                SELECT COUNT(q),
                       SUM(CASE WHEN q.status = :accepted THEN 1 ELSE 0 END)
                FROM Quotation q
                WHERE (:start IS NULL OR q.createdAt >= :start)
                  AND (:end IS NULL OR q.createdAt < :end)
                """, Object[].class)
                .setParameter("accepted", QuotationStatus.ACCEPTED)
                .setParameter("start", start)
                .setParameter("end", end)
                .getSingleResult();
    }

    public Object[] getBillingInvoiceSummary(Instant start, Instant end) {
        return entityManager.createQuery("""
                SELECT COUNT(i),
                       SUM(CASE WHEN i.status = :paid THEN 1 ELSE 0 END),
                       SUM(CASE WHEN i.status = :overdue THEN 1 ELSE 0 END),
                       COALESCE(SUM(CASE WHEN i.status <> :cancelled THEN i.totalAmount ELSE :zero END), :zero),
                       COALESCE(SUM(CASE WHEN i.status <> :cancelled THEN i.amountPaid ELSE :zero END), :zero),
                       COALESCE(SUM(CASE WHEN i.status <> :cancelled THEN i.amountDue ELSE :zero END), :zero)
                FROM Invoice i
                WHERE (:start IS NULL OR i.createdAt >= :start)
                  AND (:end IS NULL OR i.createdAt < :end)
                """, Object[].class)
                .setParameter("paid", InvoiceStatus.PAID)
                .setParameter("overdue", InvoiceStatus.OVERDUE)
                .setParameter("cancelled", InvoiceStatus.CANCELLED)
                .setParameter("zero", BigDecimal.ZERO)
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

        if (users.isEmpty()) {
            return List.of();
        }

        // Batch-aggregate across active users in 3 GROUP BY queries instead of 6*N per-user queries
        Map<Long, long[]> leadCountsByUser = new HashMap<>();
        for (Object[] row : entityManager.createQuery("""
                SELECT l.assignedTo.id,
                       COUNT(l),
                       SUM(CASE WHEN l.status = :converted THEN 1 ELSE 0 END)
                FROM Lead l
                WHERE l.isArchived = false
                  AND l.assignedTo IS NOT NULL
                  AND (:start IS NULL OR l.createdAt >= :start)
                  AND (:end IS NULL OR l.createdAt < :end)
                GROUP BY l.assignedTo.id
                """, Object[].class)
                .setParameter("converted", LeadStatus.CONVERTED)
                .setParameter("start", start)
                .setParameter("end", end)
                .getResultList()) {
            leadCountsByUser.put((Long) row[0], new long[]{toLong(row[1]), toLong(row[2])});
        }

        Map<Long, long[]> dealCountsByUser = new HashMap<>();
        Map<Long, BigDecimal> wonRevenueByUser = new HashMap<>();
        for (Object[] row : entityManager.createQuery("""
                SELECT d.assignedTo.id,
                       COUNT(d),
                       SUM(CASE WHEN d.stage = :won THEN 1 ELSE 0 END),
                       COALESCE(SUM(CASE WHEN d.stage = :won THEN d.amount ELSE :zero END), :zero)
                FROM Deal d
                WHERE d.isArchived = false
                  AND d.assignedTo IS NOT NULL
                  AND (:start IS NULL OR d.createdAt >= :start)
                  AND (:end IS NULL OR d.createdAt < :end)
                GROUP BY d.assignedTo.id
                """, Object[].class)
                .setParameter("won", DealStage.WON)
                .setParameter("zero", BigDecimal.ZERO)
                .setParameter("start", start)
                .setParameter("end", end)
                .getResultList()) {
            Long uid = (Long) row[0];
            dealCountsByUser.put(uid, new long[]{toLong(row[1]), toLong(row[2])});
            wonRevenueByUser.put(uid, toBigDecimal(row[3]));
        }

        Map<Long, Long> invoicesByUser = new HashMap<>();
        for (Object[] row : entityManager.createQuery("""
                SELECT i.createdBy.id, COUNT(i)
                FROM Invoice i
                WHERE i.createdBy IS NOT NULL
                  AND (:start IS NULL OR i.createdAt >= :start)
                  AND (:end IS NULL OR i.createdAt < :end)
                GROUP BY i.createdBy.id
                """, Object[].class)
                .setParameter("start", start)
                .setParameter("end", end)
                .getResultList()) {
            invoicesByUser.put((Long) row[0], toLong(row[1]));
        }

        List<EmployeeReportResponse> result = new ArrayList<>(users.size());
        for (Object[] u : users) {
            Long uid = (Long) u[0];
            long[] leads = leadCountsByUser.getOrDefault(uid, new long[]{0L, 0L});
            long[] deals = dealCountsByUser.getOrDefault(uid, new long[]{0L, 0L});

            result.add(EmployeeReportResponse.builder()
                    .userId(uid)
                    .fullName((String) u[1])
                    .email((String) u[2])
                    .role((RoleName) u[3])
                    .leadsAssigned(leads[0])
                    .leadsConverted(leads[1])
                    .dealsAssigned(deals[0])
                    .dealsWon(deals[1])
                    .wonRevenue(wonRevenueByUser.getOrDefault(uid, BigDecimal.ZERO))
                    .invoicesCreated(invoicesByUser.getOrDefault(uid, 0L))
                    .build());
        }
        return result;
    }

    private long toLong(Object value) {
        return value instanceof Number number ? number.longValue() : 0L;
    }

    private BigDecimal toBigDecimal(Object value) {
        if (value instanceof BigDecimal bd) {
            return bd;
        }
        return value == null ? BigDecimal.ZERO : new BigDecimal(value.toString());
    }
}