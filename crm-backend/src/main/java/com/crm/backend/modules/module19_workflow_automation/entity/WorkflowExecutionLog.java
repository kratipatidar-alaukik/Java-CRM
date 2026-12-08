package com.crm.backend.modules.module19_workflow_automation.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "workflow_execution_logs")
public class WorkflowExecutionLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "rule_id", nullable = false)
    private WorkflowRule rule;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "trigger_type", nullable = false, length = 40)
    private WorkflowTriggerType triggerType;

    @Column(name = "entity_type", nullable = false, length = 60)
    private String entityType;

    @Column(name = "entity_id")
    private Long entityId;

    @Column(name = "status", nullable = false, length = 20)
    private String status;

    @Column(name = "details", length = 500)
    private String details;

    @Column(name = "executed_at", nullable = false, updatable = false)
    private Instant executedAt;

    public static WorkflowExecutionLog create(
            WorkflowRule rule,
            String entityType,
            Long entityId,
            String status,
            String details
    ) {
        WorkflowExecutionLog log = new WorkflowExecutionLog();
        log.setRule(rule);
        log.setTriggerType(rule.getTriggerType());
        log.setEntityType(entityType);
        log.setEntityId(entityId);
        log.setStatus(status);
        log.setDetails(details);
        log.setExecutedAt(Instant.now());
        return log;
    }
}