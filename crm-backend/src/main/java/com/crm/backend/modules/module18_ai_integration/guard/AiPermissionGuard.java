package com.crm.backend.modules.module18_ai_integration.guard;

import com.crm.backend.common.exception.CrmException;
import com.crm.backend.modules.module01_auth_user_management.entity.RoleName;
import com.crm.backend.modules.module01_auth_user_management.entity.User;
import com.crm.backend.modules.module03_lead_management.entity.Lead;
import com.crm.backend.modules.module04_contact_management.entity.Contact;
import com.crm.backend.modules.module06_deal_pipeline.entity.Deal;
import com.crm.backend.modules.module08_meeting_calendar.entity.Meeting;
import com.crm.backend.modules.module12_support_ticket_management.entity.SupportTicket;
import com.crm.backend.security.principal.CustomUserDetails;
import org.springframework.stereotype.Component;

/**
 * Enforces 4-level RBAC scoping for all AI queries, scoring, summaries, and drafts
 * so AI outputs never leak CRM records outside the logged-in user's permitted hierarchy.
 */
@Component
public class AiPermissionGuard {

    public void assertCanAccessLead(CustomUserDetails actor, Lead lead) {
        if (!canAccessOwnedRecord(actor, lead.getAssignedTo(), lead.getCreatedBy())) {
            throw CrmException.forbidden("You do not have permission to run AI analysis on this lead");
        }
    }

    public void assertCanAccessContact(CustomUserDetails actor, Contact contact) {
        if (!canAccessOwnedRecord(actor, contact.getOwner(), contact.getCreatedBy())) {
            throw CrmException.forbidden("You do not have permission to run AI analysis on this contact");
        }
    }

    public void assertCanAccessDeal(CustomUserDetails actor, Deal deal) {
        if (!canAccessOwnedRecord(actor, deal.getAssignedTo(), deal.getCreatedBy())) {
            throw CrmException.forbidden("You do not have permission to run AI analysis on this deal");
        }
    }

    public void assertCanAccessMeeting(CustomUserDetails actor, Meeting meeting) {
        if (actor.getRoleName() == RoleName.SUPER_ADMIN) {
            return;
        }
        boolean participant = meeting.getParticipants() != null && meeting.getParticipants().stream()
                .anyMatch(p -> p.getUser() != null && actor.getId().equals(p.getUser().getId()));
        if (participant) {
            return;
        }
        if (meeting.getOrganizer() != null && meeting.getOrganizer().getRoleName() == RoleName.SUPER_ADMIN) {
            throw CrmException.forbidden("You do not have permission to summarize this meeting");
        }
        if (actor.getRoleName() == RoleName.ADMIN || canAccessOwnedRecord(actor, meeting.getOrganizer(), meeting.getOrganizer())) {
            return;
        }
        throw CrmException.forbidden("You do not have permission to summarize this meeting");
    }

    public void assertCanAccessTicket(CustomUserDetails actor, SupportTicket ticket) {
        if (!canAccessOwnedRecord(actor, ticket.getAssignedTo(), ticket.getCreatedBy())) {
            throw CrmException.forbidden("You do not have permission to generate AI suggestions for this ticket");
        }
    }

    public Long resolveAssigneeScope(CustomUserDetails actor) {
        return actor.getRoleName() == RoleName.EMPLOYEE ? actor.getId() : null;
    }

    public String describeScope(CustomUserDetails actor) {
        return switch (actor.getRoleName()) {
            case SUPER_ADMIN -> "Organization-wide (Super Admin)";
            case ADMIN -> "Organization-wide (Admin)";
            case TEAM_LEAD -> "Team & Direct Subordinates (Team Lead)";
            case EMPLOYEE -> "Assigned & Owned Records Only (Employee)";
        };
    }

    private boolean canAccessOwnedRecord(CustomUserDetails actor, User primaryOwner, User creator) {
        if (actor.getRoleName() == RoleName.SUPER_ADMIN) {
            return true;
        }
        boolean ownedBySuperAdmin = (primaryOwner != null && primaryOwner.getRoleName() == RoleName.SUPER_ADMIN)
                || (primaryOwner == null && creator != null && creator.getRoleName() == RoleName.SUPER_ADMIN);
        if (ownedBySuperAdmin) {
            return false;
        }
        if (actor.getRoleName() == RoleName.ADMIN) {
            return true;
        }
        if (actor.getRoleName() == RoleName.EMPLOYEE) {
            return (primaryOwner != null && actor.getId().equals(primaryOwner.getId()))
                    || (primaryOwner == null && creator != null && actor.getId().equals(creator.getId()));
        }
        // TEAM_LEAD: own records or subordinate/team records
        return matchesTeamLead(actor.getId(), primaryOwner) || matchesTeamLead(actor.getId(), creator);
    }

    private boolean matchesTeamLead(Long actorId, User user) {
        if (user == null) return false;
        if (actorId.equals(user.getId())) return true;
        boolean directReport = user.getManager() != null && actorId.equals(user.getManager().getId());
        boolean teamMember = user.getTeam() != null
                && user.getTeam().getTeamLead() != null
                && actorId.equals(user.getTeam().getTeamLead().getId());
        return directReport || teamMember;
    }
}
