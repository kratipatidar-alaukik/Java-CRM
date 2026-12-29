package com.crm.backend.modules.module08_meeting_calendar.repository;

import com.crm.backend.modules.module01_auth_user_management.entity.RoleName;
import com.crm.backend.modules.module08_meeting_calendar.entity.Meeting;
import com.crm.backend.modules.module08_meeting_calendar.entity.MeetingStatus;
import com.crm.backend.modules.module08_meeting_calendar.entity.MeetingType;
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
public interface MeetingRepository extends JpaRepository<Meeting, Long> {

    @Query("""
            SELECT DISTINCT m FROM Meeting m
            JOIN FETCH m.organizer o
            LEFT JOIN FETCH o.team
            LEFT JOIN FETCH o.manager
            LEFT JOIN FETCH m.contact
            LEFT JOIN FETCH m.participants p
            LEFT JOIN FETCH p.user
            LEFT JOIN FETCH p.contact
            WHERE m.id = :id
            """)
    Optional<Meeting> findByIdWithDetails(@Param("id") Long id);

    default Page<Meeting> searchMeetings(
            String search,
            MeetingStatus status,
            MeetingType meetingType,
            Long contactId,
            Long leadId,
            Long dealId,
            Instant fromDate,
            Instant toDate,
            Long userScopeId,
            Long teamLeadScopeId,
            boolean excludeSuperAdmin,
            Long participantScopeId,
            Pageable pageable
    ) {
        return searchMeetingsWithExcludedRole(
                search, status, meetingType, contactId, leadId, dealId, fromDate, toDate,
                userScopeId, teamLeadScopeId, excludeSuperAdmin ? RoleName.SUPER_ADMIN : null, participantScopeId, pageable
        );
    }

    @Query(
            value = """
                    SELECT m FROM Meeting m
                    JOIN FETCH m.organizer o
                    JOIN o.role r
                    LEFT JOIN FETCH o.team tm
                    LEFT JOIN FETCH o.manager mgr
                    LEFT JOIN FETCH m.contact c
                    WHERE (:status IS NULL OR m.status = :status)
                      AND (:meetingType IS NULL OR m.meetingType = :meetingType)
                      AND (:contactId IS NULL OR c.id = :contactId)
                      AND (:leadId IS NULL OR m.leadId = :leadId)
                      AND (:dealId IS NULL OR m.dealId = :dealId)
                      AND (:fromDate IS NULL OR m.endTime >= :fromDate)
                      AND (:toDate IS NULL OR m.startTime <= :toDate)
                      AND (:userScopeId IS NULL
                           OR o.id = :userScopeId
                           OR EXISTS (SELECT 1 FROM MeetingParticipant mp WHERE mp.meeting = m AND mp.user.id = :userScopeId))
                      AND (:teamLeadScopeId IS NULL
                           OR o.id = :teamLeadScopeId
                           OR mgr.id = :teamLeadScopeId
                           OR tm.teamLead.id = :teamLeadScopeId
                           OR EXISTS (SELECT 1 FROM MeetingParticipant mp WHERE mp.meeting = m AND mp.user.id = :teamLeadScopeId))
                      AND (:excludedRole IS NULL
                           OR r.name <> :excludedRole
                           OR EXISTS (SELECT 1 FROM MeetingParticipant mp WHERE mp.meeting = m AND mp.user.id = :participantScopeId))
                      AND (:search IS NULL
                           OR LOWER(m.title) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(COALESCE(m.description, '')) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(COALESCE(m.location, '')) LIKE LOWER(CONCAT('%', :search, '%')))
                    """,
            countQuery = """
                    SELECT COUNT(m) FROM Meeting m
                    JOIN m.organizer o
                    JOIN o.role r
                    LEFT JOIN o.team tm
                    LEFT JOIN o.manager mgr
                    LEFT JOIN m.contact c
                    WHERE (:status IS NULL OR m.status = :status)
                      AND (:meetingType IS NULL OR m.meetingType = :meetingType)
                      AND (:contactId IS NULL OR c.id = :contactId)
                      AND (:leadId IS NULL OR m.leadId = :leadId)
                      AND (:dealId IS NULL OR m.dealId = :dealId)
                      AND (:fromDate IS NULL OR m.endTime >= :fromDate)
                      AND (:toDate IS NULL OR m.startTime <= :toDate)
                      AND (:userScopeId IS NULL
                           OR o.id = :userScopeId
                           OR EXISTS (SELECT 1 FROM MeetingParticipant mp WHERE mp.meeting = m AND mp.user.id = :userScopeId))
                      AND (:teamLeadScopeId IS NULL
                           OR o.id = :teamLeadScopeId
                           OR mgr.id = :teamLeadScopeId
                           OR tm.teamLead.id = :teamLeadScopeId
                           OR EXISTS (SELECT 1 FROM MeetingParticipant mp WHERE mp.meeting = m AND mp.user.id = :teamLeadScopeId))
                      AND (:excludedRole IS NULL
                           OR r.name <> :excludedRole
                           OR EXISTS (SELECT 1 FROM MeetingParticipant mp WHERE mp.meeting = m AND mp.user.id = :participantScopeId))
                      AND (:search IS NULL
                           OR LOWER(m.title) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(COALESCE(m.description, '')) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(COALESCE(m.location, '')) LIKE LOWER(CONCAT('%', :search, '%')))
                    """
    )
    Page<Meeting> searchMeetingsWithExcludedRole(
            @Param("search") String search,
            @Param("status") MeetingStatus status,
            @Param("meetingType") MeetingType meetingType,
            @Param("contactId") Long contactId,
            @Param("leadId") Long leadId,
            @Param("dealId") Long dealId,
            @Param("fromDate") Instant fromDate,
            @Param("toDate") Instant toDate,
            @Param("userScopeId") Long userScopeId,
            @Param("teamLeadScopeId") Long teamLeadScopeId,
            @Param("excludedRole") RoleName excludedRole,
            @Param("participantScopeId") Long participantScopeId,
            Pageable pageable
    );

    default List<Meeting> findForCalendarRange(
            Instant fromDate,
            Instant toDate,
            Long userScopeId,
            Long teamLeadScopeId,
            boolean excludeSuperAdmin,
            Long participantScopeId
    ) {
        return findForCalendarRangeWithExcludedRole(
                fromDate, toDate, userScopeId, teamLeadScopeId,
                excludeSuperAdmin ? RoleName.SUPER_ADMIN : null, participantScopeId
        );
    }

    @Query("""
            SELECT m FROM Meeting m
            JOIN FETCH m.organizer o
            JOIN o.role r
            LEFT JOIN FETCH o.team tm
            LEFT JOIN FETCH o.manager mgr
            LEFT JOIN FETCH m.contact c
            WHERE m.endTime >= :fromDate
              AND m.startTime <= :toDate
              AND (:userScopeId IS NULL
                   OR o.id = :userScopeId
                   OR EXISTS (SELECT 1 FROM MeetingParticipant mp WHERE mp.meeting = m AND mp.user.id = :userScopeId))
              AND (:teamLeadScopeId IS NULL
                   OR o.id = :teamLeadScopeId
                   OR mgr.id = :teamLeadScopeId
                   OR tm.teamLead.id = :teamLeadScopeId
                   OR EXISTS (SELECT 1 FROM MeetingParticipant mp WHERE mp.meeting = m AND mp.user.id = :teamLeadScopeId))
              AND (:excludedRole IS NULL
                   OR r.name <> :excludedRole
                   OR EXISTS (SELECT 1 FROM MeetingParticipant mp WHERE mp.meeting = m AND mp.user.id = :participantScopeId))
            ORDER BY m.startTime ASC
            """)
    List<Meeting> findForCalendarRangeWithExcludedRole(
            @Param("fromDate") Instant fromDate,
            @Param("toDate") Instant toDate,
            @Param("userScopeId") Long userScopeId,
            @Param("teamLeadScopeId") Long teamLeadScopeId,
            @Param("excludedRole") RoleName excludedRole,
            @Param("participantScopeId") Long participantScopeId
    );

    @Query("""
            SELECT DISTINCT m FROM Meeting m
            LEFT JOIN FETCH m.participants p
            LEFT JOIN FETCH p.user
            LEFT JOIN FETCH p.contact
            WHERE m.id IN :ids
            """)
    List<Meeting> findAllByIdInWithParticipants(@Param("ids") List<Long> ids);

    @Query("""
            SELECT DISTINCT m FROM Meeting m
            JOIN FETCH m.organizer
            LEFT JOIN FETCH m.contact
            LEFT JOIN FETCH m.participants p
            LEFT JOIN FETCH p.user
            LEFT JOIN FETCH p.contact
            WHERE m.organizer.id = :organizerId
              AND m.status IN ('SCHEDULED', 'RESCHEDULED')
              AND (:excludeMeetingId IS NULL OR m.id <> :excludeMeetingId)
              AND m.startTime < :endTime
              AND m.endTime > :startTime
            ORDER BY m.startTime ASC
            """)
    List<Meeting> findOverlappingOrganizerMeetings(
            @Param("organizerId") Long organizerId,
            @Param("startTime") Instant startTime,
            @Param("endTime") Instant endTime,
            @Param("excludeMeetingId") Long excludeMeetingId
    );

    default Object[] getSummaryCounts(
            Instant todayStart,
            Instant todayEnd,
            Long userScopeId,
            Long teamLeadScopeId,
            boolean excludeSuperAdmin,
            Long participantScopeId
    ) {
        return getSummaryCountsWithExcludedRole(
                todayStart, todayEnd, userScopeId, teamLeadScopeId,
                excludeSuperAdmin ? RoleName.SUPER_ADMIN : null, participantScopeId
        );
    }

    @Query("""
            SELECT
                COUNT(m),
                SUM(CASE WHEN m.status IN ('SCHEDULED', 'RESCHEDULED') AND m.startTime >= :todayStart AND m.startTime < :todayEnd THEN 1 ELSE 0 END),
                SUM(CASE WHEN m.status = 'SCHEDULED' THEN 1 ELSE 0 END),
                SUM(CASE WHEN m.status = 'COMPLETED' THEN 1 ELSE 0 END),
                SUM(CASE WHEN m.status = 'CANCELLED' THEN 1 ELSE 0 END)
            FROM Meeting m
            JOIN m.organizer o
            JOIN o.role r
            LEFT JOIN o.team tm
            LEFT JOIN o.manager mgr
            WHERE (:userScopeId IS NULL
                   OR o.id = :userScopeId
                   OR EXISTS (SELECT 1 FROM MeetingParticipant mp WHERE mp.meeting = m AND mp.user.id = :userScopeId))
              AND (:teamLeadScopeId IS NULL
                   OR o.id = :teamLeadScopeId
                   OR mgr.id = :teamLeadScopeId
                   OR tm.teamLead.id = :teamLeadScopeId
                   OR EXISTS (SELECT 1 FROM MeetingParticipant mp WHERE mp.meeting = m AND mp.user.id = :teamLeadScopeId))
              AND (:excludedRole IS NULL
                   OR r.name <> :excludedRole
                   OR EXISTS (SELECT 1 FROM MeetingParticipant mp WHERE mp.meeting = m AND mp.user.id = :participantScopeId))
            """)
    Object[] getSummaryCountsWithExcludedRole(
            @Param("todayStart") Instant todayStart,
            @Param("todayEnd") Instant todayEnd,
            @Param("userScopeId") Long userScopeId,
            @Param("teamLeadScopeId") Long teamLeadScopeId,
            @Param("excludedRole") RoleName excludedRole,
            @Param("participantScopeId") Long participantScopeId
    );

    default long countScheduledUpcomingMeetings(
            Instant now,
            Long userScopeId,
            Long teamLeadScopeId,
            boolean excludeSuperAdmin,
            Long participantScopeId
    ) {
        return countScheduledUpcomingMeetingsWithExcludedRole(
                now, userScopeId, teamLeadScopeId,
                excludeSuperAdmin ? RoleName.SUPER_ADMIN : null, participantScopeId
        );
    }

    @Query("""
            SELECT COUNT(m) FROM Meeting m
            JOIN m.organizer o
            JOIN o.role r
            LEFT JOIN o.team tm
            LEFT JOIN o.manager mgr
            WHERE m.status = 'SCHEDULED'
              AND m.endTime >= :now
              AND (:userScopeId IS NULL
                   OR o.id = :userScopeId
                   OR EXISTS (SELECT 1 FROM MeetingParticipant mp WHERE mp.meeting = m AND mp.user.id = :userScopeId))
              AND (:teamLeadScopeId IS NULL
                   OR o.id = :teamLeadScopeId
                   OR mgr.id = :teamLeadScopeId
                   OR tm.teamLead.id = :teamLeadScopeId
                   OR EXISTS (SELECT 1 FROM MeetingParticipant mp WHERE mp.meeting = m AND mp.user.id = :teamLeadScopeId))
              AND (:excludedRole IS NULL
                   OR r.name <> :excludedRole
                   OR EXISTS (SELECT 1 FROM MeetingParticipant mp WHERE mp.meeting = m AND mp.user.id = :participantScopeId))
            """)
    long countScheduledUpcomingMeetingsWithExcludedRole(
            @Param("now") Instant now,
            @Param("userScopeId") Long userScopeId,
            @Param("teamLeadScopeId") Long teamLeadScopeId,
            @Param("excludedRole") RoleName excludedRole,
            @Param("participantScopeId") Long participantScopeId
    );

    default Object[] getChatMeetingCounts(
            Instant now,
            Long userScopeId,
            Long teamLeadScopeId,
            boolean excludeSuperAdmin,
            Long participantScopeId
    ) {
        return getChatMeetingCountsWithExcludedRole(
                now, userScopeId, teamLeadScopeId,
                excludeSuperAdmin ? RoleName.SUPER_ADMIN : null, participantScopeId
        );
    }

    @Query("""
            SELECT
                SUM(CASE WHEN m.status = 'SCHEDULED' AND m.endTime >= :now THEN 1 ELSE 0 END),
                SUM(CASE WHEN m.status = 'COMPLETED' THEN 1 ELSE 0 END)
            FROM Meeting m
            JOIN m.organizer o
            JOIN o.role r
            LEFT JOIN o.team tm
            LEFT JOIN o.manager mgr
            WHERE (:userScopeId IS NULL
                   OR o.id = :userScopeId
                   OR EXISTS (SELECT 1 FROM MeetingParticipant mp WHERE mp.meeting = m AND mp.user.id = :userScopeId))
              AND (:teamLeadScopeId IS NULL
                   OR o.id = :teamLeadScopeId
                   OR mgr.id = :teamLeadScopeId
                   OR tm.teamLead.id = :teamLeadScopeId
                   OR EXISTS (SELECT 1 FROM MeetingParticipant mp WHERE mp.meeting = m AND mp.user.id = :teamLeadScopeId))
              AND (:excludedRole IS NULL
                   OR r.name <> :excludedRole
                   OR EXISTS (SELECT 1 FROM MeetingParticipant mp WHERE mp.meeting = m AND mp.user.id = :participantScopeId))
            """)
    Object[] getChatMeetingCountsWithExcludedRole(
            @Param("now") Instant now,
            @Param("userScopeId") Long userScopeId,
            @Param("teamLeadScopeId") Long teamLeadScopeId,
            @Param("excludedRole") RoleName excludedRole,
            @Param("participantScopeId") Long participantScopeId
    );
}