package com.crm.backend.modules.module09_activity_management.repository;

import com.crm.backend.modules.module01_auth_user_management.entity.RoleName;
import com.crm.backend.modules.module09_activity_management.entity.Activity;
import com.crm.backend.modules.module09_activity_management.entity.ActivityType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;

@Repository
public interface ActivityRepository extends JpaRepository<Activity, Long> {

    @Query("""
            SELECT DISTINCT a FROM Activity a
            JOIN FETCH a.performedBy u
            LEFT JOIN FETCH u.team
            LEFT JOIN FETCH u.manager
            LEFT JOIN FETCH a.contact
            LEFT JOIN FETCH a.task
            LEFT JOIN FETCH a.meeting
            LEFT JOIN FETCH a.comments c
            LEFT JOIN FETCH c.author
            WHERE a.id = :id
            """)
    Optional<Activity> findByIdWithDetails(@Param("id") Long id);

    default Page<Activity> searchActivities(
            String search,
            ActivityType activityType,
            Long contactId,
            Long companyId,
            Long leadId,
            Long dealId,
            Boolean pinnedFilter,
            Instant fromDate,
            Instant toDate,
            Long userScopeId,
            Long teamLeadScopeId,
            boolean excludeSuperAdmin,
            Pageable pageable
    ) {
        return searchActivitiesWithExcludedRole(
                search, activityType, contactId, companyId, leadId, dealId, pinnedFilter, fromDate, toDate,
                userScopeId, teamLeadScopeId, excludeSuperAdmin ? RoleName.SUPER_ADMIN : null, pageable
        );
    }

    @Query(
            value = """
                    SELECT a FROM Activity a
                    JOIN FETCH a.performedBy u
                    JOIN u.role r
                    LEFT JOIN FETCH u.team tm
                    LEFT JOIN FETCH u.manager m
                    LEFT JOIN FETCH a.contact ct
                    LEFT JOIN FETCH a.task tsk
                    LEFT JOIN FETCH a.meeting mtg
                    WHERE (:activityType IS NULL OR a.activityType = :activityType)
                      AND (:contactId IS NULL OR ct.id = :contactId)
                      AND (:companyId IS NULL OR a.companyId = :companyId)
                      AND (:leadId IS NULL OR a.leadId = :leadId)
                      AND (:dealId IS NULL OR a.dealId = :dealId)
                      AND (:pinnedFilter IS NULL OR a.isPinned = :pinnedFilter)
                      AND (:fromDate IS NULL OR a.occurredAt >= :fromDate)
                      AND (:toDate IS NULL OR a.occurredAt <= :toDate)
                      AND (:userScopeId IS NULL OR u.id = :userScopeId)
                      AND (:teamLeadScopeId IS NULL OR u.id = :teamLeadScopeId OR m.id = :teamLeadScopeId OR tm.teamLead.id = :teamLeadScopeId)
                      AND (:excludedRole IS NULL OR r.name <> :excludedRole)
                      AND (:search IS NULL
                           OR LOWER(a.subject) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(COALESCE(a.description, '')) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(COALESCE(a.outcome, '')) LIKE LOWER(CONCAT('%', :search, '%')))
                    """,
            countQuery = """
                    SELECT COUNT(a) FROM Activity a
                    JOIN a.performedBy u
                    JOIN u.role r
                    LEFT JOIN u.team tm
                    LEFT JOIN u.manager m
                    LEFT JOIN a.contact ct
                    WHERE (:activityType IS NULL OR a.activityType = :activityType)
                      AND (:contactId IS NULL OR ct.id = :contactId)
                      AND (:companyId IS NULL OR a.companyId = :companyId)
                      AND (:leadId IS NULL OR a.leadId = :leadId)
                      AND (:dealId IS NULL OR a.dealId = :dealId)
                      AND (:pinnedFilter IS NULL OR a.isPinned = :pinnedFilter)
                      AND (:fromDate IS NULL OR a.occurredAt >= :fromDate)
                      AND (:toDate IS NULL OR a.occurredAt <= :toDate)
                      AND (:userScopeId IS NULL OR u.id = :userScopeId)
                      AND (:teamLeadScopeId IS NULL OR u.id = :teamLeadScopeId OR m.id = :teamLeadScopeId OR tm.teamLead.id = :teamLeadScopeId)
                      AND (:excludedRole IS NULL OR r.name <> :excludedRole)
                      AND (:search IS NULL
                           OR LOWER(a.subject) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(COALESCE(a.description, '')) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(COALESCE(a.outcome, '')) LIKE LOWER(CONCAT('%', :search, '%')))
                    """
    )
    Page<Activity> searchActivitiesWithExcludedRole(
            @Param("search") String search,
            @Param("activityType") ActivityType activityType,
            @Param("contactId") Long contactId,
            @Param("companyId") Long companyId,
            @Param("leadId") Long leadId,
            @Param("dealId") Long dealId,
            @Param("pinnedFilter") Boolean pinnedFilter,
            @Param("fromDate") Instant fromDate,
            @Param("toDate") Instant toDate,
            @Param("userScopeId") Long userScopeId,
            @Param("teamLeadScopeId") Long teamLeadScopeId,
            @Param("excludedRole") RoleName excludedRole,
            Pageable pageable
    );

    default Object[] getSummaryCounts(Long userScopeId, Long teamLeadScopeId, boolean excludeSuperAdmin) {
        return getSummaryCountsWithExcludedRole(
                userScopeId, teamLeadScopeId, excludeSuperAdmin ? RoleName.SUPER_ADMIN : null
        );
    }

    @Query("""
            SELECT
                COUNT(a),
                SUM(CASE WHEN a.activityType = 'CALL' THEN 1 ELSE 0 END),
                SUM(CASE WHEN a.activityType = 'EMAIL' THEN 1 ELSE 0 END),
                SUM(CASE WHEN a.activityType = 'MEETING' THEN 1 ELSE 0 END),
                SUM(CASE WHEN a.activityType = 'NOTE' THEN 1 ELSE 0 END),
                SUM(CASE WHEN a.isPinned = true THEN 1 ELSE 0 END)
            FROM Activity a
            JOIN a.performedBy u
            JOIN u.role r
            LEFT JOIN u.team tm
            LEFT JOIN u.manager m
            WHERE (:userScopeId IS NULL OR u.id = :userScopeId)
              AND (:teamLeadScopeId IS NULL OR u.id = :teamLeadScopeId OR m.id = :teamLeadScopeId OR tm.teamLead.id = :teamLeadScopeId)
              AND (:excludedRole IS NULL OR r.name <> :excludedRole)
            """)
    Object[] getSummaryCountsWithExcludedRole(
            @Param("userScopeId") Long userScopeId,
            @Param("teamLeadScopeId") Long teamLeadScopeId,
            @Param("excludedRole") RoleName excludedRole
    );
}