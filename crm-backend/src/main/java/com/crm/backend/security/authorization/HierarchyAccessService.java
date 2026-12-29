package com.crm.backend.security.authorization;

import com.crm.backend.common.exception.CrmException;
import com.crm.backend.modules.module01_auth_user_management.entity.RoleName;
import com.crm.backend.modules.module01_auth_user_management.entity.User;
import com.crm.backend.security.principal.CustomUserDetails;
import org.springframework.stereotype.Service;

@Service
public class HierarchyAccessService {

    /**
     * Ensures the acting user can create a user with {@code targetRole}.
     * An actor may only create roles strictly below their own level.
     */
    public void assertCanCreateRole(CustomUserDetails actor, RoleName targetRole) {
        if (actor.getRoleName() == RoleName.EMPLOYEE) {
            throw CrmException.forbidden("Employees are not allowed to create user accounts");
        }
        if (!actor.getRoleName().outranks(targetRole)) {
            throw CrmException.forbidden(
                    "Role " + actor.getRoleName() + " cannot create accounts with role " + targetRole
            );
        }
    }

    /**
     * Ensures the acting user can view {@code target} user's details.
     */
    public void assertCanViewUser(CustomUserDetails actor, User target) {
        if (actor.getId().equals(target.getId())) {
            return;
        }
        if (actor.getRoleName() == RoleName.SUPER_ADMIN) {
            return;
        }
        if (actor.getRoleName() == RoleName.ADMIN && actor.getRoleName().outranks(target.getRoleName())) {
            return;
        }
        if (actor.getRoleName() == RoleName.TEAM_LEAD
                && target.getRoleName() == RoleName.EMPLOYEE
                && isDirectOrTeamSubordinate(actor.getId(), target)) {
            return;
        }
        throw CrmException.forbidden("You do not have permission to view this user");
    }

    /**
     * Ensures the acting user can modify or change status of {@code target}.
     */
    public void assertCanManageUser(CustomUserDetails actor, User target) {
        if (actor.getId().equals(target.getId())) {
            throw CrmException.badRequest("Use profile endpoints to update your own account");
        }
        if (actor.getRoleName() == RoleName.EMPLOYEE) {
            throw CrmException.forbidden("Employees cannot manage other user accounts");
        }
        if (!actor.getRoleName().outranks(target.getRoleName())) {
            throw CrmException.forbidden(
                    "You cannot manage a user with role " + target.getRoleName()
            );
        }
        if (actor.getRoleName() == RoleName.TEAM_LEAD && !isDirectOrTeamSubordinate(actor.getId(), target)) {
            throw CrmException.forbidden("Team Leads can only manage employees assigned to them");
        }
    }

    /**
     * Ensures the assigned manager outranks the subordinate's role.
     */
    public void assertValidManager(RoleName subordinateRole, User manager) {
        if (manager == null) {
            return;
        }
        if (!manager.getRoleName().outranks(subordinateRole)) {
            throw CrmException.badRequest(
                    "Manager with role " + manager.getRoleName()
                            + " cannot supervise a user with role " + subordinateRole
            );
        }
    }

    private boolean isDirectOrTeamSubordinate(Long actorId, User target) {
        boolean isDirectReport = target.getManager() != null && actorId.equals(target.getManager().getId());
        boolean isTeamMember = target.getTeam() != null
                && target.getTeam().getTeamLead() != null
                && actorId.equals(target.getTeam().getTeamLead().getId());
        return isDirectReport || isTeamMember;
    }
}