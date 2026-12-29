package com.crm.backend.modules.module15_notification_management.repository;

import com.crm.backend.modules.module15_notification_management.entity.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, Long> {

    Page<Notification> findByUserIdOrderByCreatedAtDesc(Long userId, Pageable pageable);

    Page<Notification> findByUserIdAndIsReadFalseOrderByCreatedAtDesc(Long userId, Pageable pageable);

    Optional<Notification> findByIdAndUserId(Long id, Long userId);

    long countByUserIdAndIsReadFalse(Long userId);

    boolean existsByUserIdAndTitleAndEntityTypeAndEntityIdAndCreatedAtAfter(
            Long userId,
            String title,
            String entityType,
            Long entityId,
            Instant after
    );

    @Modifying
    @Query("""
            UPDATE Notification n
            SET n.isRead = true, n.readAt = :readAt
            WHERE n.user.id = :userId
              AND n.isRead = false
            """)
    int markAllAsReadForUser(@Param("userId") Long userId, @Param("readAt") Instant readAt);
}