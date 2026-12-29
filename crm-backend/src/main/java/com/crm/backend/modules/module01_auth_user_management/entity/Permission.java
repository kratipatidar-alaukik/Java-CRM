package com.crm.backend.modules.module01_auth_user_management.entity;

import com.crm.backend.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Objects;

/**
 * Granular capability code (e.g. USER_CREATE, AUDIT_READ) assignable to roles.
 * <p>
 * Permissions are seeded via Flyway V1 and managed through the RBAC UI.
 * Future modules add their own permission codes via subsequent migrations.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "permissions")
public class Permission extends BaseEntity {

    @Column(name = "code", nullable = false, unique = true, length = 100)
    private String code;

    @Column(name = "module_name", nullable = false, length = 50)
    private String moduleName;

    @Column(name = "description", length = 255)
    private String description;

    /**
     * Equality based on the unique business key {@code code},
     * safe across Hibernate proxy boundaries.
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Permission other)) return false;
        return Objects.equals(this.code, other.code);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(this.code);
    }

    @Override
    public String toString() {
        return "Permission{code='" + code + "'}";
    }
}