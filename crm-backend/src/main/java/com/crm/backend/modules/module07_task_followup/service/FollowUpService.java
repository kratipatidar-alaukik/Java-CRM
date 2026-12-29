package com.crm.backend.modules.module07_task_followup.service;

import com.crm.backend.common.dto.PagedResponse;
import com.crm.backend.common.exception.CrmException;
import com.crm.backend.modules.module01_auth_user_management.entity.RoleName;
import com.crm.backend.modules.module01_auth_user_management.entity.User;
import com.crm.backend.modules.module01_auth_user_management.repository.UserRepository;
import com.crm.backend.modules.module01_auth_user_management.service.AuditLogService;
import com.crm.backend.modules.module04_contact_management.entity.Contact;
import com.crm.backend.modules.module04_contact_management.repository.ContactRepository;
import com.crm.backend.modules.module07_task_followup.dto.followup.FollowUpRequest;
import com.crm.backend.modules.module07_task_followup.dto.followup.FollowUpResponse;
import com.crm.backend.modules.module07_task_followup.entity.FollowUp;
import com.crm.backend.modules.module07_task_followup.entity.FollowUpType;
import com.crm.backend.modules.module07_task_followup.mapper.FollowUpMapper;
import com.crm.backend.modules.module07_task_followup.repository.FollowUpRepository;
import com.crm.backend.modules.module15_notification_management.entity.NotificationType;
import com.crm.backend.modules.module15_notification_management.event.CrmNotificationEvent;
import com.crm.backend.security.principal.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class FollowUpService {

    private final FollowUpRepository followUpRepository;
    private final UserRepository userRepository;
    private final ContactRepository contactRepository;
    private final FollowUpMapper followUpMapper;
    private final AuditLogService auditLogService;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public FollowUpResponse createFollowUp(FollowUpRequest request, CustomUserDetails actor, String ipAddress) {
        User actorUser = userRepository.findByIdWithDetails(actor.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));

        User assignedTo = actorUser;
        if (request.getAssignedToId() != null) {
            if (actor.getRoleName() == RoleName.EMPLOYEE && !request.getAssignedToId().equals(actor.getId())) {
                throw CrmException.forbidden("Employees cannot schedule follow-ups for other users");
            }
            assignedTo = userRepository.findByIdWithDetails(request.getAssignedToId())
                    .orElseThrow(() -> CrmException.notFound("Assigned user not found"));
            if (actor.getRoleName() != RoleName.SUPER_ADMIN && assignedTo.getRoleName() == RoleName.SUPER_ADMIN) {
                throw CrmException.forbidden("You cannot schedule follow-ups for a Super Admin");
            }
        }

        Contact contact = request.getContactId() != null
                ? contactRepository.findByIdWithDetails(request.getContactId())
                .orElseThrow(() -> CrmException.notFound("Contact not found"))
                : null;

        FollowUp fu = new FollowUp();
        fu.setType(request.getType());
        fu.setNotes(trimOrNull(request.getNotes()));
        fu.setScheduledAt(request.getScheduledAt());
        fu.setLeadId(request.getLeadId());
        fu.setContact(contact);
        fu.setDealId(request.getDealId());
        fu.setAssignedTo(assignedTo);
        fu.setCreatedBy(actorUser);

        FollowUp saved = followUpRepository.save(fu);
        if (!assignedTo.getId().equals(actorUser.getId()) && eventPublisher != null) {
            eventPublisher.publishEvent(new CrmNotificationEvent(
                    assignedTo.getId(),
                    "Follow-Up Scheduled",
                    actorUser.getFullName() + " scheduled a " + saved.getType() + " follow-up for you",
                    NotificationType.TASK_ASSIGNED,
                    "FollowUp",
                    saved.getId()
            ));
        }
        auditLogService.log(actorUser, "FOLLOW_UP_CREATED", "FollowUp", saved.getId(), "{\"type\":\"" + saved.getType() + "\"}", ipAddress);

        return followUpMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public PagedResponse<FollowUpResponse> listFollowUps(
            FollowUpType type,
            Long contactId,
            Long leadId,
            Long dealId,
            Boolean completedOnly,
            Pageable pageable,
            CustomUserDetails actor
    ) {
        Long assigneeScopeId = actor.getRoleName() == RoleName.EMPLOYEE ? actor.getId() : null;
        Long teamLeadScopeId = actor.getRoleName() == RoleName.TEAM_LEAD ? actor.getId() : null;
        boolean excludeSuperAdmin = actor.getRoleName() != RoleName.SUPER_ADMIN;
        String completionFilter = completedOnly == null ? null : (completedOnly ? "COMPLETED" : "PENDING");

        Page<FollowUpResponse> page = followUpRepository
                .searchFollowUps(type, contactId, leadId, dealId, completionFilter, assigneeScopeId, teamLeadScopeId, excludeSuperAdmin, pageable)
                .map(followUpMapper::toResponse);

        return PagedResponse.from(page);
    }

    @Transactional
    public FollowUpResponse completeFollowUp(Long id, CustomUserDetails actor, String ipAddress) {
        FollowUp fu = followUpRepository.findByIdWithDetails(id)
                .orElseThrow(() -> CrmException.notFound("Follow-up not found with id: " + id));

        assertCanAccess(actor, fu);

        if (fu.getCompletedAt() != null) {
            throw CrmException.badRequest("Follow-up is already completed");
        }

        fu.setCompletedAt(Instant.now());
        FollowUp saved = followUpRepository.save(fu);

        User actorUser = userRepository.findById(actor.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));
        auditLogService.log(actorUser, "FOLLOW_UP_COMPLETED", "FollowUp", saved.getId(), "{}", ipAddress);

        return followUpMapper.toResponse(saved);
    }

    private void assertCanAccess(CustomUserDetails actor, FollowUp fu) {
        if (actor.getRoleName() == RoleName.SUPER_ADMIN) {
            return;
        }
        User assignee = fu.getAssignedTo();
        if (assignee != null && assignee.getRoleName() == RoleName.SUPER_ADMIN) {
            throw CrmException.forbidden("Super Admin follow-ups are restricted to Super Admin");
        }
        if (actor.getRoleName() == RoleName.ADMIN) {
            return;
        }
        if (assignee != null && actor.getId().equals(assignee.getId())) {
            return;
        }
        if (actor.getRoleName() == RoleName.TEAM_LEAD && assignee != null) {
            boolean direct = assignee.getManager() != null && actor.getId().equals(assignee.getManager().getId());
            boolean team = assignee.getTeam() != null && assignee.getTeam().getTeamLead() != null
                    && actor.getId().equals(assignee.getTeam().getTeamLead().getId());
            if (direct || team) return;
        }
        throw CrmException.forbidden("You do not have permission to modify this follow-up");
    }

    private String trimOrNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}