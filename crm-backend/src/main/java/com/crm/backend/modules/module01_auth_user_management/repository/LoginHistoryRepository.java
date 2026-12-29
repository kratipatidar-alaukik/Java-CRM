package com.crm.backend.modules.module01_auth_user_management.repository;

import com.crm.backend.modules.module01_auth_user_management.entity.LoginHistory;
import com.crm.backend.modules.module01_auth_user_management.entity.LoginStatus;
import com.crm.backend.modules.module01_auth_user_management.entity.RoleName;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface LoginHistoryRepository extends JpaRepository<LoginHistory, Long> {

    Page<LoginHistory> findByUserIdOrderByLoggedInAtDesc(Long userId, Pageable pageable);

    default Page<LoginHistory> searchLoginHistory(
            Long userId,
            LoginStatus status,
            String email,
            boolean excludeSuperAdmin,
            Pageable pageable
    ) {
        return searchLoginHistoryWithExcludedRole(
                userId,
                status,
                email,
                excludeSuperAdmin ? RoleName.SUPER_ADMIN : null,
                pageable
        );
    }

    @Query(
            value = """
                    SELECT lh FROM LoginHistory lh
                    LEFT JOIN FETCH lh.user u
                    LEFT JOIN u.role r
                    WHERE (:userId IS NULL OR u.id = :userId)
                      AND (:status IS NULL OR lh.status = :status)
                      AND (:email IS NULL OR LOWER(lh.emailAttempted) LIKE LOWER(CONCAT('%', :email, '%')))
                      AND (:excludedRole IS NULL OR (
                           (u IS NULL OR r.name <> :excludedRole)
                           AND NOT EXISTS (
                               SELECT 1 FROM User su LEFT JOIN su.role sur WHERE LOWER(su.email) = LOWER(lh.emailAttempted)
                                 AND sur.name = :excludedRole
                           )
                      ))
                    """,
            countQuery = """
                    SELECT COUNT(lh) FROM LoginHistory lh
                    LEFT JOIN lh.user u
                    LEFT JOIN u.role r
                    WHERE (:userId IS NULL OR u.id = :userId)
                      AND (:status IS NULL OR lh.status = :status)
                      AND (:email IS NULL OR LOWER(lh.emailAttempted) LIKE LOWER(CONCAT('%', :email, '%')))
                      AND (:excludedRole IS NULL OR (
                           (u IS NULL OR r.name <> :excludedRole)
                           AND NOT EXISTS (
                               SELECT 1 FROM User su LEFT JOIN su.role sur WHERE LOWER(su.email) = LOWER(lh.emailAttempted)
                                 AND sur.name = :excludedRole
                           )
                      ))
                    """
    )
    Page<LoginHistory> searchLoginHistoryWithExcludedRole(
            @Param("userId") Long userId,
            @Param("status") LoginStatus status,
            @Param("email") String email,
            @Param("excludedRole") RoleName excludedRole,
            Pageable pageable
    );
}