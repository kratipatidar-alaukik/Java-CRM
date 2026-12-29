package com.crm.backend.modules.module01_auth_user_management.entity;

import com.crm.backend.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.Objects;


@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "users")
public class User extends BaseEntity {

    @Column(name = "first_name", nullable = false, length = 100)
    private String firstName;

    @Column(name = "last_name", nullable = false, length = 100)
    private String lastName;

    @Column(name = "email", nullable = false, unique = true, length = 150)
    private String email;

    @Column(name = "phone", length = 20)
    private String phone;

    /**
     * BCrypt-hashed password. Never exposed in DTOs or logs.
     */
    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "role_id", nullable = false)
    private Role role;

    /**
     * Direct supervisor in the 4-level hierarchy.
     * <ul>
     *   <li>SUPER_ADMIN → null</li>
     *   <li>ADMIN → a SUPER_ADMIN</li>
     *   <li>TEAM_LEAD → an ADMIN</li>
     *   <li>EMPLOYEE → a TEAM_LEAD</li>
     * </ul>
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "manager_id")
    private User manager;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "team_id")
    private Team team;

    @Column(name = "is_active", nullable = false)
    private Boolean isActive = true;

    /**
     * Incremented on logout, password change, reset, or deactivation.
     * JWTs carrying an older version are rejected by {@code JwtAuthenticationFilter}.
     */
    @Column(name = "token_version", nullable = false)
    private Integer tokenVersion = 0;

    @Column(name = "last_login_at")
    private Instant lastLoginAt;

    /**
     * The user who created this account (null for the seeded Super Admin).
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private User createdBy;

    // --- Convenience methods ---

    public String getFullName() {
        return firstName + " " + lastName;
    }

    public RoleName getRoleName() {
        return role != null ? role.getName() : null;
    }

    public int getHierarchyLevel() {
        return role != null ? role.getHierarchyLevel() : Integer.MAX_VALUE;
    }

    public void incrementTokenVersion() {
        this.tokenVersion = this.tokenVersion + 1;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof User other)) return false;
        return Objects.equals(this.email, other.email);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(this.email);
    }

    @Override
    public String toString() {
        return "User{email='" + email + "', role=" + getRoleName() + ", active=" + isActive + "}";
    }
}