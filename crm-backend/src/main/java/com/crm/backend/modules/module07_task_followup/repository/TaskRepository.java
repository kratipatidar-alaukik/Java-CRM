package com.crm.backend.modules.module07_task_followup.repository;

import com.crm.backend.modules.module07_task_followup.entity.Task;
import com.crm.backend.modules.module07_task_followup.entity.TaskPriority;
import com.crm.backend.modules.module07_task_followup.entity.TaskStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public interface TaskRepository extends JpaRepository<Task, Long> {

    @Query("""
            SELECT t FROM Task t
            JOIN FETCH t.assignee a
            LEFT JOIN FETCH a.team
            LEFT JOIN FETCH a.manager
            JOIN FETCH t.createdBy
            LEFT JOIN FETCH t.contact
            WHERE t.id = :id
            """)
    Optional<Task> findByIdWithDetails(@Param("id") Long id);

    @Query(
            value = """
                    SELECT t FROM Task t
                    JOIN FETCH t.assignee a
                    LEFT JOIN FETCH a.team tm
                    LEFT JOIN FETCH a.manager m
                    JOIN FETCH t.createdBy
                    LEFT JOIN FETCH t.contact c
                    WHERE (:status IS NULL OR t.status = :status)
                      AND (:priority IS NULL OR t.priority = :priority)
                      AND (:contactId IS NULL OR c.id = :contactId)
                      AND (:leadId IS NULL OR t.leadId = :leadId)
                      AND (:dealId IS NULL OR t.dealId = :dealId)
                      AND (:overdueOnly = false OR (t.dueDate < :now AND t.status IN ('PENDING', 'IN_PROGRESS')))
                      AND (:assigneeScopeId IS NULL OR a.id = :assigneeScopeId)
                      AND (:teamLeadScopeId IS NULL OR a.id = :teamLeadScopeId OR m.id = :teamLeadScopeId OR tm.teamLead.id = :teamLeadScopeId)
                      AND (:search IS NULL
                           OR LOWER(t.title) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(COALESCE(t.description, '')) LIKE LOWER(CONCAT('%', :search, '%')))
                    """,
            countQuery = """
                    SELECT COUNT(t) FROM Task t
                    JOIN t.assignee a
                    LEFT JOIN a.team tm
                    LEFT JOIN a.manager m
                    LEFT JOIN t.contact c
                    WHERE (:status IS NULL OR t.status = :status)
                      AND (:priority IS NULL OR t.priority = :priority)
                      AND (:contactId IS NULL OR c.id = :contactId)
                      AND (:leadId IS NULL OR t.leadId = :leadId)
                      AND (:dealId IS NULL OR t.dealId = :dealId)
                      AND (:overdueOnly = false OR (t.dueDate < :now AND t.status IN ('PENDING', 'IN_PROGRESS')))
                      AND (:assigneeScopeId IS NULL OR a.id = :assigneeScopeId)
                      AND (:teamLeadScopeId IS NULL OR a.id = :teamLeadScopeId OR m.id = :teamLeadScopeId OR tm.teamLead.id = :teamLeadScopeId)
                      AND (:search IS NULL
                           OR LOWER(t.title) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(COALESCE(t.description, '')) LIKE LOWER(CONCAT('%', :search, '%')))
                    """
    )
    Page<Task> searchTasks(
            @Param("search") String search,
            @Param("status") TaskStatus status,
            @Param("priority") TaskPriority priority,
            @Param("contactId") Long contactId,
            @Param("leadId") Long leadId,
            @Param("dealId") Long dealId,
            @Param("overdueOnly") boolean overdueOnly,
            @Param("now") Instant now,
            @Param("assigneeScopeId") Long assigneeScopeId,
            @Param("teamLeadScopeId") Long teamLeadScopeId,
            Pageable pageable
    );

    @Query("""
            SELECT t FROM Task t
            JOIN FETCH t.assignee
            WHERE t.dueDate < :now
              AND t.status IN ('PENDING', 'IN_PROGRESS')
            ORDER BY t.dueDate ASC
            """)
    List<Task> findAllOverdue(@Param("now") Instant now);

    @Query("""
            SELECT t FROM Task t
            JOIN FETCH t.assignee
            WHERE t.dueDate BETWEEN :from AND :to
              AND t.status IN ('PENDING', 'IN_PROGRESS')
            ORDER BY t.dueDate ASC
            """)
    List<Task> findUpcomingDueBetween(@Param("from") Instant from, @Param("to") Instant to);
}