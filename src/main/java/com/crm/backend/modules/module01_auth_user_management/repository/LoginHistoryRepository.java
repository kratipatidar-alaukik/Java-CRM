package com.crm.backend.modules.module01_auth_user_management.repository;

import com.crm.backend.modules.module01_auth_user_management.entity.LoginHistory;
import com.crm.backend.modules.module01_auth_user_management.entity.LoginStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface LoginHistoryRepository extends JpaRepository<LoginHistory, Long> {

    Page<LoginHistory> findByUserIdOrderByLoggedInAtDesc(Long userId, Pageable pageable);

    @Query(
            value = """
                    SELECT lh FROM LoginHistory lh
                    LEFT JOIN FETCH lh.user u
                    WHERE (:userId IS NULL OR u.id = :userId)
                      AND (:status IS NULL OR lh.status = :status)
                      AND (:email IS NULL OR LOWER(lh.emailAttempted) LIKE LOWER(CONCAT('%', :email, '%')))
                    """,
            countQuery = """
                    SELECT COUNT(lh) FROM LoginHistory lh
                    LEFT JOIN lh.user u
                    WHERE (:userId IS NULL OR u.id = :userId)
                      AND (:status IS NULL OR lh.status = :status)
                      AND (:email IS NULL OR LOWER(lh.emailAttempted) LIKE LOWER(CONCAT('%', :email, '%')))
                    """
    )
    Page<LoginHistory> searchLoginHistory(
            @Param("userId") Long userId,
            @Param("status") LoginStatus status,
            @Param("email") String email,
            Pageable pageable
    );
}