package com.crm.backend.modules.module10_communication_webhooks.repository;

import com.crm.backend.modules.module10_communication_webhooks.entity.CommunicationChannel;
import com.crm.backend.modules.module10_communication_webhooks.entity.CommunicationMessage;
import com.crm.backend.modules.module10_communication_webhooks.entity.DeliveryStatus;
import com.crm.backend.modules.module10_communication_webhooks.entity.MessageDirection;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CommunicationMessageRepository extends JpaRepository<CommunicationMessage, Long> {

    Optional<CommunicationMessage> findByProviderMessageId(String providerMessageId);

    Optional<CommunicationMessage> findByIdempotencyKey(String idempotencyKey);

    @Query("""
            SELECT m FROM CommunicationMessage m
            LEFT JOIN FETCH m.contact
            LEFT JOIN FETCH m.lead
            LEFT JOIN FETCH m.deal
            LEFT JOIN FETCH m.assignedTo a
            LEFT JOIN FETCH a.team
            LEFT JOIN FETCH m.sentBy s
            WHERE m.id = :id
            """)
    Optional<CommunicationMessage> findByIdWithDetails(@Param("id") Long id);

    @Query(
            value = """
                    SELECT m FROM CommunicationMessage m
                    LEFT JOIN FETCH m.contact c
                    LEFT JOIN FETCH m.lead l
                    LEFT JOIN FETCH m.deal d
                    LEFT JOIN FETCH m.assignedTo a
                    LEFT JOIN FETCH a.manager am
                    LEFT JOIN FETCH a.team at
                    LEFT JOIN FETCH m.sentBy s
                    LEFT JOIN FETCH s.manager sm
                    WHERE (:channel IS NULL OR m.channel = :channel)
                      AND (:direction IS NULL OR m.direction = :direction)
                      AND (:status IS NULL OR m.status = :status)
                      AND (:contactId IS NULL OR c.id = :contactId)
                      AND (:userScopeId IS NULL OR a.id = :userScopeId OR s.id = :userScopeId)
                      AND (:teamLeadScopeId IS NULL
                           OR a.id = :teamLeadScopeId
                           OR am.id = :teamLeadScopeId
                           OR at.teamLead.id = :teamLeadScopeId
                           OR s.id = :teamLeadScopeId
                           OR sm.id = :teamLeadScopeId)
                      AND (:search IS NULL
                           OR LOWER(m.recipientAddress) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(COALESCE(m.senderAddress, '')) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(COALESCE(m.subject, '')) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(m.body) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(COALESCE(c.firstName, '')) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(COALESCE(c.lastName, '')) LIKE LOWER(CONCAT('%', :search, '%')))
                    """,
            countQuery = """
                    SELECT COUNT(m) FROM CommunicationMessage m
                    LEFT JOIN m.contact c
                    LEFT JOIN m.assignedTo a
                    LEFT JOIN a.manager am
                    LEFT JOIN a.team at
                    LEFT JOIN m.sentBy s
                    LEFT JOIN s.manager sm
                    WHERE (:channel IS NULL OR m.channel = :channel)
                      AND (:direction IS NULL OR m.direction = :direction)
                      AND (:status IS NULL OR m.status = :status)
                      AND (:contactId IS NULL OR c.id = :contactId)
                      AND (:userScopeId IS NULL OR a.id = :userScopeId OR s.id = :userScopeId)
                      AND (:teamLeadScopeId IS NULL
                           OR a.id = :teamLeadScopeId
                           OR am.id = :teamLeadScopeId
                           OR at.teamLead.id = :teamLeadScopeId
                           OR s.id = :teamLeadScopeId
                           OR sm.id = :teamLeadScopeId)
                      AND (:search IS NULL
                           OR LOWER(m.recipientAddress) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(COALESCE(m.senderAddress, '')) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(COALESCE(m.subject, '')) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(m.body) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(COALESCE(c.firstName, '')) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(COALESCE(c.lastName, '')) LIKE LOWER(CONCAT('%', :search, '%')))
                    """
    )
    Page<CommunicationMessage> searchMessages(
            @Param("search") String search,
            @Param("channel") CommunicationChannel channel,
            @Param("direction") MessageDirection direction,
            @Param("status") DeliveryStatus status,
            @Param("contactId") Long contactId,
            @Param("userScopeId") Long userScopeId,
            @Param("teamLeadScopeId") Long teamLeadScopeId,
            Pageable pageable
    );

    @Query("""
            SELECT m.channel, m.direction, m.status, COUNT(m)
            FROM CommunicationMessage m
            LEFT JOIN m.assignedTo a
            LEFT JOIN a.manager am
            LEFT JOIN a.team at
            LEFT JOIN m.sentBy s
            LEFT JOIN s.manager sm
            WHERE (:userScopeId IS NULL OR a.id = :userScopeId OR s.id = :userScopeId)
              AND (:teamLeadScopeId IS NULL
                   OR a.id = :teamLeadScopeId
                   OR am.id = :teamLeadScopeId
                   OR at.teamLead.id = :teamLeadScopeId
                   OR s.id = :teamLeadScopeId
                   OR sm.id = :teamLeadScopeId)
            GROUP BY m.channel, m.direction, m.status
            """)
    List<Object[]> summarizeCounts(
            @Param("userScopeId") Long userScopeId,
            @Param("teamLeadScopeId") Long teamLeadScopeId
    );
}
