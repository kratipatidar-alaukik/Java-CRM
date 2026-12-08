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

    public BigDecimal sumTotalInvoiced(Long createdById) {
        return entityManager.createQuery("""
                SELECT COALESCE(SUM(i.totalAmount), 0) FROM Invoice i
                WHERE i.status <> :cancelled
                  AND (:createdById IS NULL OR i.createdBy.id = :createdById)
                """, BigDecimal.class)
                .setParameter("cancelled", InvoiceStatus.CANCELLED)
                .setParameter("createdById", createdById)
                .getSingleResult();
    }

    public BigDecimal sumCollectedRevenue(Long createdById) {
        return entityManager.createQuery("""
                SELECT COALESCE(SUM(i.amountPaid), 0) FROM Invoice i
                WHERE i.status <> :cancelled
                  AND (:createdById IS NULL OR i.createdBy.id = :createdById)
                """, BigDecimal.class)
                .setParameter("cancelled", InvoiceStatus.CANCELLED)
                .setParameter("createdById", createdById)
                .getSingleResult();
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

        List<EmployeePerformanceResponse> result = new ArrayList<>();
        for (Object[] u : users) {
            Long userId = (Long) u[0];
            String fullName = (String) u[1];
            RoleName role = (RoleName) u[2];

            long leadsHandled = entityManager.createQuery("""
                    SELECT COUNT(l) FROM Lead l
                    WHERE l.isArchived = false AND l.assignedTo.id = :uid
                    """, Long.class)
                    .setParameter("uid", userId)
                    .getSingleResult();

            long convertedLeads = entityManager.createQuery("""
                    SELECT COUNT(l) FROM Lead l
                    WHERE l.isArchived = false AND l.assignedTo.id = :uid AND l.status = :converted
                    """, Long.class)
                    .setParameter("uid", userId)
                    .setParameter("converted", LeadStatus.CONVERTED)
                    .getSingleResult();

            long dealsWon = countWonDeals(userId);
            BigDecimal wonRevenue = sumWonRevenue(userId);

            result.add(EmployeePerformanceResponse.builder()
                    .userId(userId)
                    .fullName(fullName)
                    .role(role)
                    .leadsHandled(leadsHandled)
                    .convertedLeads(convertedLeads)
                    .dealsWon(dealsWon)
                    .wonRevenue(wonRevenue)
                    .build());
        }
        return result;
    }
}