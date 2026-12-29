package com.crm.backend.modules.module01_auth_user_management.repository;

import com.crm.backend.modules.module01_auth_user_management.entity.AuditLog;
import com.crm.backend.modules.module01_auth_user_management.entity.RoleName;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    default Page<AuditLog> searchAuditLogs(
            Long actorUserId,
            String entityType,
            Long entityId,
            String action,
            boolean excludeSuperAdmin,
            Pageable pageable
    ) {
        return searchAuditLogsWithExcludedRole(
                actorUserId,
                entityType,
                entityId,
                action,
                excludeSuperAdmin ? RoleName.SUPER_ADMIN : null,
                pageable
        );
    }

    @Query(
            value = """
                    SELECT al FROM AuditLog al
                    LEFT JOIN FETCH al.actor au
                    LEFT JOIN au.role aur
                    WHERE (:actorUserId IS NULL OR au.id = :actorUserId)
                      AND (:entityType IS NULL OR al.entityType = :entityType)
                      AND (:entityId IS NULL OR al.entityId = :entityId)
                      AND (:action IS NULL OR LOWER(al.action) LIKE LOWER(CONCAT('%', :action, '%')))
                      AND (:excludedRole IS NULL OR (
                           (au IS NULL OR aur.name <> :excludedRole)
                           AND NOT (al.entityType = 'User' AND EXISTS (
                               SELECT 1 FROM User su LEFT JOIN su.role sur WHERE su.id = al.entityId
                                 AND sur.name = :excludedRole
                           ))
                      ))
                    """,
            countQuery = """
                    SELECT COUNT(al) FROM AuditLog al
                    LEFT JOIN al.actor au
                    LEFT JOIN au.role aur
                    WHERE (:actorUserId IS NULL OR au.id = :actorUserId)
                      AND (:entityType IS NULL OR al.entityType = :entityType)
                      AND (:entityId IS NULL OR al.entityId = :entityId)
                      AND (:action IS NULL OR LOWER(al.action) LIKE LOWER(CONCAT('%', :action, '%')))
                      AND (:excludedRole IS NULL OR (
                           (au IS NULL OR aur.name <> :excludedRole)
                           AND NOT (al.entityType = 'User' AND EXISTS (
                               SELECT 1 FROM User su LEFT JOIN su.role sur WHERE su.id = al.entityId
                                 AND sur.name = :excludedRole
                           ))
                      ))
                    """
    )
    Page<AuditLog> searchAuditLogsWithExcludedRole(
            @Param("actorUserId") Long actorUserId,
            @Param("entityType") String entityType,
            @Param("entityId") Long entityId,
            @Param("action") String action,
            @Param("excludedRole") RoleName excludedRole,
            Pageable pageable
    );
}