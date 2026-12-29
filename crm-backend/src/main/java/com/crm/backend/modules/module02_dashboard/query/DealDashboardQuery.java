package com.crm.backend.modules.module02_dashboard.query;

import com.crm.backend.modules.module01_auth_user_management.entity.RoleName;
import com.crm.backend.modules.module02_dashboard.dto.ChartSeriesResponse;
import com.crm.backend.modules.module02_dashboard.dto.EmployeePerformanceResponse;
import com.crm.backend.modules.module03_lead_management.entity.LeadStatus;
import com.crm.backend.modules.module06_deal_pipeline.entity.DealStage;
import com.crm.backend.modules.module14_quotation_invoice.entity.InvoiceStatus;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class DealDashboardQuery {

    @PersistenceContext
    private EntityManager entityManager;

    public long countTotalDeals(Long assignedToId) {
        return entityManager.createQuery("""
                SELECT COUNT(d) FROM Deal d
                WHERE d.isArchived = false
                  AND (:assignedToId IS NULL OR d.assignedTo.id = :assignedToId)
                """, Long.class)
                .setParameter("assignedToId", assignedToId)
                .getSingleResult();
    }

    public long countWonDeals(Long assignedToId) {
        return entityManager.createQuery("""
                SELECT COUNT(d) FROM Deal d
                WHERE d.isArchived = false
                  AND d.stage = :won
                  AND (:assignedToId IS NULL OR d.assignedTo.id = :assignedToId)
                """, Long.class)
                .setParameter("won", DealStage.WON)
                .setParameter("assignedToId", assignedToId)
                .getSingleResult();
    }

    public BigDecimal sumWonRevenue(Long assignedToId) {
        return entityManager.createQuery("""
                SELECT COALESCE(SUM(d.amount), 0) FROM Deal d
                WHERE d.isArchived = false
                  AND d.stage = :won
                  AND (:assignedToId IS NULL OR d.assignedTo.id = :assignedToId)
                """, BigDecimal.class)
                .setParameter("won", DealStage.WON)
                .setParameter("assignedToId", assignedToId)
                .getSingleResult();
    }

    public BigDecimal sumOpenPipelineValue(Long assignedToId) {
        return entityManager.createQuery("""
                SELECT COALESCE(SUM(d.amount), 0) FROM Deal d
                WHERE d.isArchived = false
                  AND d.stage NOT IN (:won, :lost)
                  AND (:assignedToId IS NULL OR d.assignedTo.id = :assignedToId)
                """, BigDecimal.class)
                .setParameter("won", DealStage.WON)
                .setParameter("lost", DealStage.LOST)
                .setParameter("assignedToId", assignedToId)
                .getSingleResult();
    }

    public ChartSeriesResponse getPipelineByStage(Long assignedToId) {
        List<Object[]> rows = entityManager.createQuery("""
                SELECT d.stage, COUNT(d), COALESCE(SUM(d.amount), 0) FROM Deal d
                WHERE d.isArchived = false
                  AND (:assignedToId IS NULL OR d.assignedTo.id = :assignedToId)
                GROUP BY d.stage
                """, Object[].class)
                .setParameter("assignedToId", assignedToId)
                .getResultList();

        Map<DealStage, Long> countMap = new EnumMap<>(DealStage.class);
        Map<DealStage, BigDecimal> valueMap = new EnumMap<>(DealStage.class);
        for (Object[] row : rows) {
            DealStage stage = (DealStage) row[0];
            countMap.put(stage, ((Number) row[1]).longValue());
            valueMap.put(stage, (BigDecimal) row[2]);
        }

        List<String> labels = new ArrayList<>();
        List<Long> counts = new ArrayList<>();
        List<BigDecimal> values = new ArrayList<>();
        for (DealStage stage : DealStage.values()) {
            labels.add(stage.name());
            counts.add(countMap.getOrDefault(stage, 0L));
            values.add(valueMap.getOrDefault(stage, BigDecimal.ZERO));
        }

        return ChartSeriesResponse.builder()
                .labels(labels)
                .counts(counts)
                .values(values)
                .build();
    }

    public BigDecimal[] getInvoiceTotals(Long createdById) {
        Object[] row = entityManager.createQuery("""
                SELECT COALESCE(SUM(i.totalAmount), 0), COALESCE(SUM(i.amountPaid), 0)
                FROM Invoice i
                WHERE i.status <> :cancelled
                  AND (:createdById IS NULL OR i.createdBy.id = :createdById)
                """, Object[].class)
                .setParameter("cancelled", InvoiceStatus.CANCELLED)
                .setParameter("createdById", createdById)
                .getSingleResult();

        BigDecimal totalInvoiced = row[0] != null ? (BigDecimal) row[0] : BigDecimal.ZERO;
        BigDecimal collectedRevenue = row[1] != null ? (BigDecimal) row[1] : BigDecimal.ZERO;
        return new BigDecimal[]{totalInvoiced, collectedRevenue};
    }

    public BigDecimal sumTotalInvoiced(Long createdById) {
        return getInvoiceTotals(createdById)[0];
    }

    public BigDecimal sumCollectedRevenue(Long createdById) {
        return getInvoiceTotals(createdById)[1];
    }

    public List<EmployeePerformanceResponse> getTopPerformers(int limit) {
        List<Object[]> users = entityManager.createQuery("""
                SELECT u.id, CONCAT(u.firstName, ' ', u.lastName), u.role.name
                FROM User u
                WHERE u.isActive = true
                  AND u.role.name <> :superAdmin
                ORDER BY u.id ASC
                """, Object[].class)
                .setParameter("superAdmin", RoleName.SUPER_ADMIN)
                .setMaxResults(limit)
                .getResultList();

        if (users.isEmpty()) {
            return List.of();
        }

        List<Long> userIds = users.stream().map(u -> (Long) u[0]).toList();

        Map<Long, long[]> leadStats = new HashMap<>();
        List<Object[]> leadRows = entityManager.createQuery("""
                SELECT l.assignedTo.id,
                       COUNT(l),
                       SUM(CASE WHEN l.status = :converted THEN 1 ELSE 0 END)
                FROM Lead l
                WHERE l.isArchived = false
                  AND l.assignedTo.id IN :userIds
                GROUP BY l.assignedTo.id
                """, Object[].class)
                .setParameter("converted", LeadStatus.CONVERTED)
                .setParameter("userIds", userIds)
                .getResultList();

        for (Object[] row : leadRows) {
            Long uid = (Long) row[0];
            long handled = row[1] != null ? ((Number) row[1]).longValue() : 0L;
            long converted = row[2] != null ? ((Number) row[2]).longValue() : 0L;
            leadStats.put(uid, new long[]{handled, converted});
        }

        Map<Long, Long> wonDealCounts = new HashMap<>();
        Map<Long, BigDecimal> wonRevenues = new HashMap<>();
        List<Object[]> dealRows = entityManager.createQuery("""
                SELECT d.assignedTo.id, COUNT(d), COALESCE(SUM(d.amount), 0)
                FROM Deal d
                WHERE d.isArchived = false
                  AND d.stage = :won
                  AND d.assignedTo.id IN :userIds
                GROUP BY d.assignedTo.id
                """, Object[].class)
                .setParameter("won", DealStage.WON)
                .setParameter("userIds", userIds)
                .getResultList();

        for (Object[] row : dealRows) {
            Long uid = (Long) row[0];
            wonDealCounts.put(uid, row[1] != null ? ((Number) row[1]).longValue() : 0L);
            wonRevenues.put(uid, row[2] != null ? (BigDecimal) row[2] : BigDecimal.ZERO);
        }

        List<EmployeePerformanceResponse> result = new ArrayList<>();
        for (Object[] u : users) {
            Long userId = (Long) u[0];
            String fullName = (String) u[1];
            RoleName role = (RoleName) u[2];
            long[] leads = leadStats.getOrDefault(userId, new long[]{0L, 0L});

            result.add(EmployeePerformanceResponse.builder()
                    .userId(userId)
                    .fullName(fullName)
                    .role(role)
                    .leadsHandled(leads[0])
                    .convertedLeads(leads[1])
                    .dealsWon(wonDealCounts.getOrDefault(userId, 0L))
                    .wonRevenue(wonRevenues.getOrDefault(userId, BigDecimal.ZERO))
                    .build());
        }
        return result;
    }
}