package com.crm.backend.modules.module02_dashboard.query;

import com.crm.backend.modules.module02_dashboard.dto.ChartSeriesResponse;
import com.crm.backend.modules.module03_lead_management.entity.LeadStatus;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Component
public class LeadDashboardQuery {

    @PersistenceContext
    private EntityManager entityManager;

    public long countTotalLeads(Long assignedToId) {
        return entityManager.createQuery("""
                SELECT COUNT(l) FROM Lead l
                WHERE l.isArchived = false
                  AND (:assignedToId IS NULL OR l.assignedTo.id = :assignedToId)
                """, Long.class)
                .setParameter("assignedToId", assignedToId)
                .getSingleResult();
    }

    public long countConvertedLeads(Long assignedToId) {
        return entityManager.createQuery("""
                SELECT COUNT(l) FROM Lead l
                WHERE l.isArchived = false
                  AND l.status = :status
                  AND (:assignedToId IS NULL OR l.assignedTo.id = :assignedToId)
                """, Long.class)
                .setParameter("status", LeadStatus.CONVERTED)
                .setParameter("assignedToId", assignedToId)
                .getSingleResult();
    }

    public ChartSeriesResponse getLeadsByStatus(Long assignedToId) {
        List<Object[]> rows = entityManager.createQuery("""
                SELECT l.status, COUNT(l) FROM Lead l
                WHERE l.isArchived = false
                  AND (:assignedToId IS NULL OR l.assignedTo.id = :assignedToId)
                GROUP BY l.status
                """, Object[].class)
                .setParameter("assignedToId", assignedToId)
                .getResultList();

        Map<LeadStatus, Long> map = new EnumMap<>(LeadStatus.class);
        for (Object[] row : rows) {
            map.put((LeadStatus) row[0], ((Number) row[1]).longValue());
        }

        List<String> labels = new ArrayList<>();
        List<Long> counts = new ArrayList<>();
        for (LeadStatus status : LeadStatus.values()) {
            labels.add(status.name());
            counts.add(map.getOrDefault(status, 0L));
        }

        return ChartSeriesResponse.builder()
                .labels(labels)
                .counts(counts)
                .values(List.of())
                .build();
    }

    public ChartSeriesResponse getLeadsBySource(Long assignedToId) {
        List<Object[]> rows = entityManager.createQuery("""
                SELECT COALESCE(s.name, 'Unassigned'), COUNT(l) FROM Lead l
                LEFT JOIN l.source s
                WHERE l.isArchived = false
                  AND (:assignedToId IS NULL OR l.assignedTo.id = :assignedToId)
                GROUP BY s.name
                ORDER BY COUNT(l) DESC
                """, Object[].class)
                .setParameter("assignedToId", assignedToId)
                .getResultList();

        List<String> labels = new ArrayList<>();
        List<Long> counts = new ArrayList<>();
        for (Object[] row : rows) {
            labels.add((String) row[0]);
            counts.add(((Number) row[1]).longValue());
        }

        return ChartSeriesResponse.builder()
                .labels(labels)
                .counts(counts)
                .values(List.<BigDecimal>of())
                .build();
    }
}
