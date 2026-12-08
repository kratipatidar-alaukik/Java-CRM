package com.crm.backend.modules.module19_workflow_automation.repository;

import com.crm.backend.modules.module19_workflow_automation.entity.WorkflowRule;
import com.crm.backend.modules.module19_workflow_automation.entity.WorkflowTriggerType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface WorkflowRuleRepository extends JpaRepository<WorkflowRule, Long> {

    @Query("""
            SELECT r FROM WorkflowRule r
            LEFT JOIN FETCH r.actionTargetUser
            LEFT JOIN FETCH r.createdBy
            WHERE r.triggerType = :triggerType
              AND r.isActive = true
            """)
    List<WorkflowRule> findActiveByTriggerType(@Param("triggerType") WorkflowTriggerType triggerType);

    @Query("""
            SELECT r FROM WorkflowRule r
            LEFT JOIN FETCH r.actionTargetUser
            LEFT JOIN FETCH r.createdBy
            WHERE r.id = :id
            """)
    Optional<WorkflowRule> findByIdWithDetails(@Param("id") Long id);

    @Query(
            value = """
                    SELECT r FROM WorkflowRule r
                    LEFT JOIN FETCH r.actionTargetUser
                    LEFT JOIN FETCH r.createdBy
                    WHERE (:activeOnly IS NULL OR r.isActive = :activeOnly)
                      AND (:triggerType IS NULL OR r.triggerType = :triggerType)
                    """,
            countQuery = """
                    SELECT COUNT(r) FROM WorkflowRule r
                    WHERE (:activeOnly IS NULL OR r.isActive = :activeOnly)
                      AND (:triggerType IS NULL OR r.triggerType = :triggerType)
                    """
    )
    Page<WorkflowRule> searchRules(
            @Param("triggerType") WorkflowTriggerType triggerType,
            @Param("activeOnly") Boolean activeOnly,
            Pageable pageable
    );
}