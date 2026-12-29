package com.crm.backend.modules.module01_auth_user_management.repository;

import com.crm.backend.modules.module01_auth_user_management.entity.PasswordResetToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;

@Repository
public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, Long> {

    @Query("""
            SELECT prt FROM PasswordResetToken prt
            JOIN FETCH prt.user
            WHERE prt.tokenHash = :tokenHash
            """)
    Optional<PasswordResetToken> findByTokenHashWithUser(@Param("tokenHash") String tokenHash);

    /**
     * Marks all active (unused) reset tokens for a user as used when a new token is issued
     * or after a successful password reset.
     */
    @Modifying
    @Query("""
            UPDATE PasswordResetToken prt
            SET prt.usedAt = :usedAt
            WHERE prt.user.id = :userId
              AND prt.usedAt IS NULL
            """)
    int invalidateAllActiveTokensForUser(
            @Param("userId") Long userId,
            @Param("usedAt") Instant usedAt
    );

    @Modifying
    @Query("""
            DELETE FROM PasswordResetToken prt
            WHERE prt.expiresAt < :cutoff
            """)
    int deleteAllExpiredBefore(@Param("cutoff") Instant cutoff);
}