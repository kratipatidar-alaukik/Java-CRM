package com.crm.backend.modules.module01_auth_user_management.repository;

import com.crm.backend.modules.module01_auth_user_management.entity.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    @Query(
            value = """
                    SELECT al FROM AuditLog al
                    LEFT JOIN FETCH al.actor au
                    WHERE (:actorUserId IS NULL OR au.id = :actorUserId)
                      AND (:entityType IS NULL OR al.entityType = :entityType)
                      AND (:entityId IS NULL OR al.entityId = :entityId)
                      AND (:action IS NULL OR LOWER(al.action) LIKE LOWER(CONCAT('%', :action, '%')))
                    """,
            countQuery = """
                    SELECT COUNT(al) FROM AuditLog al
                    LEFT JOIN al.actor au
                    WHERE (:actorUserId IS NULL OR au.id = :actorUserId)
                      AND (:entityType IS NULL OR al.entityType = :entityType)
                      AND (:entityId IS NULL OR al.entityId = :entityId)
                      AND (:action IS NULL OR LOWER(al.action) LIKE LOWER(CONCAT('%', :action, '%')))
                    """
    )
    Page<AuditLog> searchAuditLogs(
            @Param("actorUserId") Long actorUserId,
            @Param("entityType") String entityType,
            @Param("entityId") Long entityId,
            @Param("action") String action,
            Pageable pageable
    );
}