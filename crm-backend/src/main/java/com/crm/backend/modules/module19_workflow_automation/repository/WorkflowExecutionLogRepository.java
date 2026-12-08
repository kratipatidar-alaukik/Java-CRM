package com.crm.backend.modules.module19_workflow_automation.repository;

import com.crm.backend.modules.module19_workflow_automation.entity.WorkflowExecutionLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface WorkflowExecutionLogRepository extends JpaRepository<WorkflowExecutionLog, Long> {

    @Query(
            value = """
                    SELECT l FROM WorkflowExecutionLog l
                    JOIN FETCH l.rule r
                    WHERE (:ruleId IS NULL OR r.id = :ruleId)
                    """,
            countQuery = """
                    SELECT COUNT(l) FROM WorkflowExecutionLog l
                    WHERE (:ruleId IS NULL OR l.rule.id = :ruleId)
                    """
    )
    Page<WorkflowExecutionLog> searchLogs(@Param("ruleId") Long ruleId, Pageable pageable);
}