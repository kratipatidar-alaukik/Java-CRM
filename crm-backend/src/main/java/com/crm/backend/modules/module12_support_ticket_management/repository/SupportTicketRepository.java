package com.crm.backend.modules.module12_support_ticket_management.repository;

import com.crm.backend.modules.module01_auth_user_management.entity.RoleName;
import com.crm.backend.modules.module12_support_ticket_management.entity.SupportTicket;
import com.crm.backend.modules.module12_support_ticket_management.entity.TicketCategory;
import com.crm.backend.modules.module12_support_ticket_management.entity.TicketPriority;
import com.crm.backend.modules.module12_support_ticket_management.entity.TicketStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;

@Repository
public interface SupportTicketRepository extends JpaRepository<SupportTicket, Long> {

    @Query("""
            SELECT DISTINCT t FROM SupportTicket t
            LEFT JOIN FETCH t.assignedTo a
            LEFT JOIN FETCH a.team
            LEFT JOIN FETCH a.manager
            JOIN FETCH t.createdBy cb
            LEFT JOIN FETCH cb.team
            LEFT JOIN FETCH cb.manager
            LEFT JOIN FETCH t.contact
            LEFT JOIN FETCH t.comments c
            LEFT JOIN FETCH c.author
            WHERE t.id = :id
            """)
    Optional<SupportTicket> findByIdWithDetails(@Param("id") Long id);

    default Page<SupportTicket> searchTickets(
            String search,
            TicketStatus status,
            TicketPriority priority,
            TicketCategory category,
            Long contactId,
            Instant slaBefore,
            Long userScopeId,
            Long teamLeadScopeId,
            boolean excludeSuperAdmin,
            Pageable pageable
    ) {
        return searchTicketsWithExcludedRole(
                search, status, priority, category, contactId, slaBefore, userScopeId, teamLeadScopeId,
                excludeSuperAdmin ? RoleName.SUPER_ADMIN : null, pageable
        );
    }

    @Query(
            value = """
                    SELECT t FROM SupportTicket t
                    LEFT JOIN FETCH t.assignedTo a
                    LEFT JOIN a.role ar
                    LEFT JOIN FETCH a.team atm
                    LEFT JOIN FETCH a.manager am
                    JOIN FETCH t.createdBy cb
                    JOIN cb.role cbr
                    LEFT JOIN FETCH cb.team ctm
                    LEFT JOIN FETCH cb.manager cm
                    LEFT JOIN FETCH t.contact ct
                    WHERE (:status IS NULL OR t.status = :status)
                      AND (:priority IS NULL OR t.priority = :priority)
                      AND (:category IS NULL OR t.category = :category)
                      AND (:contactId IS NULL OR ct.id = :contactId)
                      AND (:slaBefore IS NULL
                           OR (t.slaDueAt IS NOT NULL AND t.slaDueAt < :slaBefore AND t.status NOT IN ('RESOLVED', 'CLOSED')))
                      AND (:userScopeId IS NULL OR a.id = :userScopeId OR cb.id = :userScopeId)
                      AND (:teamLeadScopeId IS NULL
                           OR a.id = :teamLeadScopeId
                           OR am.id = :teamLeadScopeId
                           OR atm.teamLead.id = :teamLeadScopeId
                           OR cb.id = :teamLeadScopeId
                           OR cm.id = :teamLeadScopeId
                           OR ctm.teamLead.id = :teamLeadScopeId)
                      AND (:excludedRole IS NULL
                           OR ((a IS NULL OR ar.name <> :excludedRole)
                               AND (a IS NOT NULL OR cbr.name <> :excludedRole)))
                      AND (:search IS NULL
                           OR LOWER(t.ticketNumber) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(t.subject) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(COALESCE(t.description, '')) LIKE LOWER(CONCAT('%', :search, '%')))
                    """,
            countQuery = """
                    SELECT COUNT(t) FROM SupportTicket t
                    LEFT JOIN t.assignedTo a
                    LEFT JOIN a.role ar
                    LEFT JOIN a.team atm
                    LEFT JOIN a.manager am
                    JOIN t.createdBy cb
                    JOIN cb.role cbr
                    LEFT JOIN cb.team ctm
                    LEFT JOIN cb.manager cm
                    LEFT JOIN t.contact ct
                    WHERE (:status IS NULL OR t.status = :status)
                      AND (:priority IS NULL OR t.priority = :priority)
                      AND (:category IS NULL OR t.category = :category)
                      AND (:contactId IS NULL OR ct.id = :contactId)
                      AND (:slaBefore IS NULL
                           OR (t.slaDueAt IS NOT NULL AND t.slaDueAt < :slaBefore AND t.status NOT IN ('RESOLVED', 'CLOSED')))
                      AND (:userScopeId IS NULL OR a.id = :userScopeId OR cb.id = :userScopeId)
                      AND (:teamLeadScopeId IS NULL
                           OR a.id = :teamLeadScopeId
                           OR am.id = :teamLeadScopeId
                           OR atm.teamLead.id = :teamLeadScopeId
                           OR cb.id = :teamLeadScopeId
                           OR cm.id = :teamLeadScopeId
                           OR ctm.teamLead.id = :teamLeadScopeId)
                      AND (:excludedRole IS NULL
                           OR ((a IS NULL OR ar.name <> :excludedRole)
                               AND (a IS NOT NULL OR cbr.name <> :excludedRole)))
                      AND (:search IS NULL
                           OR LOWER(t.ticketNumber) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(t.subject) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(COALESCE(t.description, '')) LIKE LOWER(CONCAT('%', :search, '%')))
                    """
    )
    Page<SupportTicket> searchTicketsWithExcludedRole(
            @Param("search") String search,
            @Param("status") TicketStatus status,
            @Param("priority") TicketPriority priority,
            @Param("category") TicketCategory category,
            @Param("contactId") Long contactId,
            @Param("slaBefore") Instant slaBefore,
            @Param("userScopeId") Long userScopeId,
            @Param("teamLeadScopeId") Long teamLeadScopeId,
            @Param("excludedRole") RoleName excludedRole,
            Pageable pageable
    );

    default Object[] getSummaryCounts(Instant now, Long userScopeId, Long teamLeadScopeId, boolean excludeSuperAdmin) {
        return getSummaryCountsWithExcludedRole(
                now, userScopeId, teamLeadScopeId, excludeSuperAdmin ? RoleName.SUPER_ADMIN : null
        );
    }

    @Query("""
            SELECT
                COUNT(t),
                SUM(CASE WHEN t.status IN ('OPEN', 'REOPENED') THEN 1 ELSE 0 END),
                SUM(CASE WHEN t.status IN ('IN_PROGRESS', 'WAITING_ON_CUSTOMER') THEN 1 ELSE 0 END),
                SUM(CASE WHEN t.status IN ('RESOLVED', 'CLOSED') THEN 1 ELSE 0 END),
                SUM(CASE WHEN t.slaDueAt IS NOT NULL AND t.slaDueAt < :now AND t.status NOT IN ('RESOLVED', 'CLOSED') THEN 1 ELSE 0 END),
                SUM(CASE WHEN t.status = 'OPEN' THEN 1 ELSE 0 END),
                SUM(CASE WHEN t.status = 'RESOLVED' THEN 1 ELSE 0 END)
            FROM SupportTicket t
            LEFT JOIN t.assignedTo a
            LEFT JOIN a.role ar
            LEFT JOIN a.team atm
            LEFT JOIN a.manager am
            JOIN t.createdBy cb
            JOIN cb.role cbr
            LEFT JOIN cb.team ctm
            LEFT JOIN cb.manager cm
            WHERE (:userScopeId IS NULL OR a.id = :userScopeId OR cb.id = :userScopeId)
              AND (:teamLeadScopeId IS NULL
                   OR a.id = :teamLeadScopeId
                   OR am.id = :teamLeadScopeId
                   OR atm.teamLead.id = :teamLeadScopeId
                   OR cb.id = :teamLeadScopeId
                   OR cm.id = :teamLeadScopeId
                   OR ctm.teamLead.id = :teamLeadScopeId)
              AND (:excludedRole IS NULL
                   OR ((a IS NULL OR ar.name <> :excludedRole)
                       AND (a IS NOT NULL OR cbr.name <> :excludedRole)))
            """)
    Object[] getSummaryCountsWithExcludedRole(
            @Param("now") Instant now,
            @Param("userScopeId") Long userScopeId,
            @Param("teamLeadScopeId") Long teamLeadScopeId,
            @Param("excludedRole") RoleName excludedRole
    );
}