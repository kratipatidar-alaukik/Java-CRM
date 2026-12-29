package com.crm.backend.modules.module07_task_followup.repository;

import com.crm.backend.modules.module01_auth_user_management.entity.RoleName;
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

    default Page<Task> searchTasks(
            String search,
            TaskStatus status,
            TaskPriority priority,
            Long contactId,
            Long leadId,
            Long dealId,
            Instant overdueBefore,
            Long assigneeScopeId,
            Long teamLeadScopeId,
            boolean excludeSuperAdmin,
            Pageable pageable
    ) {
        return searchTasksWithExcludedRole(
                search, status, priority, contactId, leadId, dealId, overdueBefore,
                assigneeScopeId, teamLeadScopeId, excludeSuperAdmin ? RoleName.SUPER_ADMIN : null, pageable
        );
    }

    @Query(
            value = """
                    SELECT t FROM Task t
                    JOIN FETCH t.assignee a
                    JOIN a.role r
                    LEFT JOIN FETCH a.team tm
                    LEFT JOIN FETCH a.manager m
                    JOIN FETCH t.createdBy
                    LEFT JOIN FETCH t.contact c
                    WHERE (:status IS NULL OR t.status = :status)
                      AND (:priority IS NULL OR t.priority = :priority)
                      AND (:contactId IS NULL OR c.id = :contactId)
                      AND (:leadId IS NULL OR t.leadId = :leadId)
                      AND (:dealId IS NULL OR t.dealId = :dealId)
                      AND (:overdueBefore IS NULL OR (t.dueDate < :overdueBefore AND t.status IN ('PENDING', 'IN_PROGRESS')))
                      AND (:assigneeScopeId IS NULL OR a.id = :assigneeScopeId)
                      AND (:teamLeadScopeId IS NULL OR a.id = :teamLeadScopeId OR m.id = :teamLeadScopeId OR tm.teamLead.id = :teamLeadScopeId)
                      AND (:excludedRole IS NULL OR r.name <> :excludedRole)
                      AND (:search IS NULL
                           OR LOWER(t.title) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(COALESCE(t.description, '')) LIKE LOWER(CONCAT('%', :search, '%')))
                    """,
            countQuery = """
                    SELECT COUNT(t) FROM Task t
                    JOIN t.assignee a
                    JOIN a.role r
                    LEFT JOIN a.team tm
                    LEFT JOIN a.manager m
                    LEFT JOIN t.contact c
                    WHERE (:status IS NULL OR t.status = :status)
                      AND (:priority IS NULL OR t.priority = :priority)
                      AND (:contactId IS NULL OR c.id = :contactId)
                      AND (:leadId IS NULL OR t.leadId = :leadId)
                      AND (:dealId IS NULL OR t.dealId = :dealId)
                      AND (:overdueBefore IS NULL OR (t.dueDate < :overdueBefore AND t.status IN ('PENDING', 'IN_PROGRESS')))
                      AND (:assigneeScopeId IS NULL OR a.id = :assigneeScopeId)
                      AND (:teamLeadScopeId IS NULL OR a.id = :teamLeadScopeId OR m.id = :teamLeadScopeId OR tm.teamLead.id = :teamLeadScopeId)
                      AND (:excludedRole IS NULL OR r.name <> :excludedRole)
                      AND (:search IS NULL
                           OR LOWER(t.title) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(COALESCE(t.description, '')) LIKE LOWER(CONCAT('%', :search, '%')))
                    """
    )
    Page<Task> searchTasksWithExcludedRole(
            @Param("search") String search,
            @Param("status") TaskStatus status,
            @Param("priority") TaskPriority priority,
            @Param("contactId") Long contactId,
            @Param("leadId") Long leadId,
            @Param("dealId") Long dealId,
            @Param("overdueBefore") Instant overdueBefore,
            @Param("assigneeScopeId") Long assigneeScopeId,
            @Param("teamLeadScopeId") Long teamLeadScopeId,
            @Param("excludedRole") RoleName excludedRole,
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

    default long countPendingTasks(Long assigneeScopeId, Long teamLeadScopeId, boolean excludeSuperAdmin) {
        return countPendingTasksWithExcludedRole(
                assigneeScopeId, teamLeadScopeId, excludeSuperAdmin ? RoleName.SUPER_ADMIN : null
        );
    }

    @Query("""
            SELECT COUNT(t) FROM Task t
            JOIN t.assignee a
            JOIN a.role r
            LEFT JOIN a.team tm
            LEFT JOIN a.manager m
            WHERE t.status = 'PENDING'
              AND (:assigneeScopeId IS NULL OR a.id = :assigneeScopeId)
              AND (:teamLeadScopeId IS NULL OR a.id = :teamLeadScopeId OR m.id = :teamLeadScopeId OR tm.teamLead.id = :teamLeadScopeId)
              AND (:excludedRole IS NULL OR r.name <> :excludedRole)
            """)
    long countPendingTasksWithExcludedRole(
            @Param("assigneeScopeId") Long assigneeScopeId,
            @Param("teamLeadScopeId") Long teamLeadScopeId,
            @Param("excludedRole") RoleName excludedRole
    );

    default Object[] getChatTaskCounts(Instant now, Long assigneeScopeId, Long teamLeadScopeId, boolean excludeSuperAdmin) {
        return getChatTaskCountsWithExcludedRole(
                now, assigneeScopeId, teamLeadScopeId, excludeSuperAdmin ? RoleName.SUPER_ADMIN : null
        );
    }

    @Query("""
            SELECT
                SUM(CASE WHEN t.dueDate < :now AND t.status IN ('PENDING', 'IN_PROGRESS') THEN 1 ELSE 0 END),
                SUM(CASE WHEN t.status = 'PENDING' THEN 1 ELSE 0 END),
                SUM(CASE WHEN t.status = 'COMPLETED' THEN 1 ELSE 0 END)
            FROM Task t
            JOIN t.assignee a
            JOIN a.role r
            LEFT JOIN a.team tm
            LEFT JOIN a.manager m
            WHERE (:assigneeScopeId IS NULL OR a.id = :assigneeScopeId)
              AND (:teamLeadScopeId IS NULL OR a.id = :teamLeadScopeId OR m.id = :teamLeadScopeId OR tm.teamLead.id = :teamLeadScopeId)
              AND (:excludedRole IS NULL OR r.name <> :excludedRole)
            """)
    Object[] getChatTaskCountsWithExcludedRole(
            @Param("now") Instant now,
            @Param("assigneeScopeId") Long assigneeScopeId,
            @Param("teamLeadScopeId") Long teamLeadScopeId,
            @Param("excludedRole") RoleName excludedRole
    );
    default List<Task> findForCalendarRange(
            Instant fromDate,
            Instant toDate,
            Long assigneeScopeId,
            Long teamLeadScopeId,
            boolean excludeSuperAdmin
    ) {
        return findForCalendarRangeWithExcludedRole(
                fromDate, toDate, assigneeScopeId, teamLeadScopeId,
                excludeSuperAdmin ? RoleName.SUPER_ADMIN : null
        );
    }

    @Query("""
            SELECT t FROM Task t
            JOIN FETCH t.assignee a
            JOIN a.role r
            LEFT JOIN FETCH a.team tm
            LEFT JOIN FETCH a.manager m
            LEFT JOIN FETCH t.contact c
            WHERE t.dueDate IS NOT NULL
              AND t.dueDate >= :fromDate
              AND t.dueDate <= :toDate
              AND (:assigneeScopeId IS NULL OR a.id = :assigneeScopeId)
              AND (:teamLeadScopeId IS NULL OR a.id = :teamLeadScopeId OR m.id = :teamLeadScopeId OR tm.teamLead.id = :teamLeadScopeId)
              AND (:excludedRole IS NULL OR r.name <> :excludedRole)
            ORDER BY t.dueDate ASC
            """)
    List<Task> findForCalendarRangeWithExcludedRole(
            @Param("fromDate") Instant fromDate,
            @Param("toDate") Instant toDate,
            @Param("assigneeScopeId") Long assigneeScopeId,
            @Param("teamLeadScopeId") Long teamLeadScopeId,
            @Param("excludedRole") RoleName excludedRole
    );
}