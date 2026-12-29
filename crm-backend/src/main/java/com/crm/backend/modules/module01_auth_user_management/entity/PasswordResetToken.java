package com.crm.backend.modules.module01_auth_user_management.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * Stores a SHA-256 hash of a password reset token (never the raw token).
 * <p>
 * Lifecycle: Created → Used (or Expired).
 * Does NOT extend BaseEntity — immutable record with no {@code updated_at}.
 * <p>
 * The raw token is generated once, sent to the user's email, and immediately
 * discarded on the server side. Only the SHA-256 hash is persisted.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "password_reset_tokens")
public class PasswordResetToken {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    /**
     * SHA-256 hash of the raw reset token. Unique and indexed.
     */
    @Column(name = "token_hash", nullable = false, unique = true, length = 255)
    private String tokenHash;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    /**
     * Set to the current timestamp when the token is successfully consumed.
     * Null means the token has not been used yet.
     */
    @Column(name = "used_at")
    private Instant usedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    // --- Lifecycle & query helpers ---

    public boolean isExpired() {
        return Instant.now().isAfter(this.expiresAt);
    }

    public boolean isUsed() {
        return this.usedAt != null;
    }

    public boolean isValid() {
        return !isExpired() && !isUsed();
    }

    public void markUsed() {
        this.usedAt = Instant.now();
    }

    /**
     * Factory method to create a new password reset token record.
     *
     * @param user       the user requesting the reset
     * @param tokenHash  SHA-256 hash of the raw token
     * @param expiresAt  expiration timestamp
     */
    public static PasswordResetToken create(User user, String tokenHash, Instant expiresAt) {
        PasswordResetToken token = new PasswordResetToken();
        token.setUser(user);
        token.setTokenHash(tokenHash);
        token.setExpiresAt(expiresAt);
        token.setCreatedAt(Instant.now());
        return token;
    }

    @Override
    public String toString() {
        return "PasswordResetToken{userId=" + (user != null ? user.getId() : null) +
               ", expired=" + isExpired() + ", used=" + isUsed() + "}";
    }
}
