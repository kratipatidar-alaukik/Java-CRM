package com.crm.backend.modules.module01_auth_user_management.entity;

import lombok.Getter;

/**
 * Fixed four-level CRM user hierarchy.
 * <p>
 * Level 1 (highest) → Level 4 (lowest).
 * Used for management-scope checks, visibility rules, and subordinate validation.
 */
@Getter
public enum RoleName {

    SUPER_ADMIN(1),
    ADMIN(2),
    TEAM_LEAD(3),
    EMPLOYEE(4);

    private final int hierarchyLevel;

    RoleName(int hierarchyLevel) {
        this.hierarchyLevel = hierarchyLevel;
    }

    /**
     * Returns true if this role is strictly higher in the hierarchy than the target.
     * Example: ADMIN.outranks(TEAM_LEAD) → true
     */
    public boolean outranks(RoleName target) {
        return this.hierarchyLevel < target.hierarchyLevel;
    }

    /**
     * Returns true if this role is at the same level or higher than the target.
     */
    public boolean outranksOrEquals(RoleName target) {
        return this.hierarchyLevel <= target.hierarchyLevel;
    }
}