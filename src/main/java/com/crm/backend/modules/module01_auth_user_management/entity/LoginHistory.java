package com.crm.backend.modules.module01_auth_user_management.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;

/**
 * Immutable record of every login attempt (successful or failed).
 * <p>
 * Does NOT extend BaseEntity because login_history has no {@code updated_at}
 * column — records are write-once and never modified.
 * <p>
 * {@code userId} is nullable to capture login attempts with unknown email addresses.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "login_history")
public class LoginHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    @Column(name = "email_attempted", nullable = false, length = 150)
    private String emailAttempted;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "status", nullable = false, length = 30)
    private LoginStatus status;

    @Column(name = "ip_address", length = 45)
    private String ipAddress;

    @Column(name = "user_agent", length = 500)
    private String userAgent;

    @Column(name = "failure_reason", length = 255)
    private String failureReason;

    @Column(name = "logged_in_at", nullable = false, updatable = false)
    private Instant loggedInAt;

    /**
     * Factory method for recording a successful login.
     */
    public static LoginHistory success(User user, String ipAddress, String userAgent) {
        LoginHistory record = new LoginHistory();
        record.setUser(user);
        record.setEmailAttempted(user.getEmail());
        record.setStatus(LoginStatus.SUCCESS);
        record.setIpAddress(ipAddress);
        record.setUserAgent(userAgent);
        record.setLoggedInAt(Instant.now());
        return record;
    }

    /**
     * Factory method for recording a failed login attempt.
     */
    public static LoginHistory failed(String email, String reason, String ipAddress, String userAgent) {
        LoginHistory record = new LoginHistory();
        record.setEmailAttempted(email);
        record.setStatus(LoginStatus.FAILED);
        record.setFailureReason(reason);
        record.setIpAddress(ipAddress);
        record.setUserAgent(userAgent);
        record.setLoggedInAt(Instant.now());
        return record;
    }

    /**
     * Factory method for recording a login attempt against a deactivated account.
     */
    public static LoginHistory inactiveAccount(User user, String ipAddress, String userAgent) {
        LoginHistory record = new LoginHistory();
        record.setUser(user);
        record.setEmailAttempted(user.getEmail());
        record.setStatus(LoginStatus.INACTIVE_ACCOUNT);
        record.setFailureReason("Account is deactivated");
        record.setIpAddress(ipAddress);
        record.setUserAgent(userAgent);
        record.setLoggedInAt(Instant.now());
        return record;
    }

    @Override
    public String toString() {
        return "LoginHistory{email='" + emailAttempted + "', status=" + status + "}";
    }
}
