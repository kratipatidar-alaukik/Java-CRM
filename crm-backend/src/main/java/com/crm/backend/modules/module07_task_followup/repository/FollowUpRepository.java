package com.crm.backend.modules.module07_task_followup.repository;

import com.crm.backend.modules.module01_auth_user_management.entity.RoleName;
import com.crm.backend.modules.module07_task_followup.entity.FollowUp;
import com.crm.backend.modules.module07_task_followup.entity.FollowUpType;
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
public interface FollowUpRepository extends JpaRepository<FollowUp, Long> {

    @Query("""
            SELECT f FROM FollowUp f
            JOIN FETCH f.assignedTo a
            LEFT JOIN FETCH a.team
            LEFT JOIN FETCH a.manager
            JOIN FETCH f.createdBy
            LEFT JOIN FETCH f.contact
            WHERE f.id = :id
            """)
    Optional<FollowUp> findByIdWithDetails(@Param("id") Long id);

    default Page<FollowUp> searchFollowUps(
            FollowUpType type,
            Long contactId,
            Long leadId,
            Long dealId,
            String completionFilter,
            Long assigneeScopeId,
            Long teamLeadScopeId,
            boolean excludeSuperAdmin,
            Pageable pageable
    ) {
        return searchFollowUpsWithExcludedRole(
                type, contactId, leadId, dealId, completionFilter, assigneeScopeId, teamLeadScopeId,
                excludeSuperAdmin ? RoleName.SUPER_ADMIN : null, pageable
        );
    }

    @Query(
            value = """
                    SELECT f FROM FollowUp f
                    JOIN FETCH f.assignedTo a
                    JOIN a.role r
                    LEFT JOIN FETCH a.team tm
                    LEFT JOIN FETCH a.manager m
                    JOIN FETCH f.createdBy
                    LEFT JOIN FETCH f.contact c
                    WHERE (:type IS NULL OR f.type = :type)
                      AND (:contactId IS NULL OR c.id = :contactId)
                      AND (:leadId IS NULL OR f.leadId = :leadId)
                      AND (:dealId IS NULL OR f.dealId = :dealId)
                      AND (:completionFilter IS NULL
                           OR (:completionFilter = 'COMPLETED' AND f.completedAt IS NOT NULL)
                           OR (:completionFilter = 'PENDING' AND f.completedAt IS NULL))
                      AND (:assigneeScopeId IS NULL OR a.id = :assigneeScopeId)
                      AND (:teamLeadScopeId IS NULL OR a.id = :teamLeadScopeId OR m.id = :teamLeadScopeId OR tm.teamLead.id = :teamLeadScopeId)
                      AND (:excludedRole IS NULL OR r.name <> :excludedRole)
                    """,
            countQuery = """
                    SELECT COUNT(f) FROM FollowUp f
                    JOIN f.assignedTo a
                    JOIN a.role r
                    LEFT JOIN a.team tm
                    LEFT JOIN a.manager m
                    LEFT JOIN f.contact c
                    WHERE (:type IS NULL OR f.type = :type)
                      AND (:contactId IS NULL OR c.id = :contactId)
                      AND (:leadId IS NULL OR f.leadId = :leadId)
                      AND (:dealId IS NULL OR f.dealId = :dealId)
                      AND (:completionFilter IS NULL
                           OR (:completionFilter = 'COMPLETED' AND f.completedAt IS NOT NULL)
                           OR (:completionFilter = 'PENDING' AND f.completedAt IS NULL))
                      AND (:assigneeScopeId IS NULL OR a.id = :assigneeScopeId)
                      AND (:teamLeadScopeId IS NULL OR a.id = :teamLeadScopeId OR m.id = :teamLeadScopeId OR tm.teamLead.id = :teamLeadScopeId)
                      AND (:excludedRole IS NULL OR r.name <> :excludedRole)
                    """
    )
    Page<FollowUp> searchFollowUpsWithExcludedRole(
            @Param("type") FollowUpType type,
            @Param("contactId") Long contactId,
            @Param("leadId") Long leadId,
            @Param("dealId") Long dealId,
            @Param("completionFilter") String completionFilter,
            @Param("assigneeScopeId") Long assigneeScopeId,
            @Param("teamLeadScopeId") Long teamLeadScopeId,
            @Param("excludedRole") RoleName excludedRole,
            Pageable pageable
    );

    default List<FollowUp> findForCalendarRange(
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
            SELECT f FROM FollowUp f
            JOIN FETCH f.assignedTo a
            JOIN a.role r
            LEFT JOIN FETCH a.team tm
            LEFT JOIN FETCH a.manager m
            LEFT JOIN FETCH f.contact c
            WHERE f.scheduledAt >= :fromDate
              AND f.scheduledAt <= :toDate
              AND (:assigneeScopeId IS NULL OR a.id = :assigneeScopeId)
              AND (:teamLeadScopeId IS NULL OR a.id = :teamLeadScopeId OR m.id = :teamLeadScopeId OR tm.teamLead.id = :teamLeadScopeId)
              AND (:excludedRole IS NULL OR r.name <> :excludedRole)
            ORDER BY f.scheduledAt ASC
            """)
    List<FollowUp> findForCalendarRangeWithExcludedRole(
            @Param("fromDate") Instant fromDate,
            @Param("toDate") Instant toDate,
            @Param("assigneeScopeId") Long assigneeScopeId,
            @Param("teamLeadScopeId") Long teamLeadScopeId,
            @Param("excludedRole") RoleName excludedRole
    );
}