package com.crm.backend.modules.module03_lead_management.service;

import com.crm.backend.common.dto.PagedResponse;
import com.crm.backend.common.exception.CrmException;
import com.crm.backend.modules.module01_auth_user_management.entity.RoleName;
import com.crm.backend.modules.module01_auth_user_management.entity.User;
import com.crm.backend.modules.module01_auth_user_management.repository.UserRepository;
import com.crm.backend.modules.module01_auth_user_management.service.AuditLogService;
import com.crm.backend.modules.module03_lead_management.dto.CreateLeadRequest;
import com.crm.backend.modules.module03_lead_management.dto.LeadResponse;
import com.crm.backend.modules.module03_lead_management.dto.UpdateLeadRequest;
import com.crm.backend.modules.module03_lead_management.entity.Lead;
import com.crm.backend.modules.module03_lead_management.entity.LeadPriority;
import com.crm.backend.modules.module03_lead_management.entity.LeadSource;
import com.crm.backend.modules.module03_lead_management.entity.LeadStatus;
import com.crm.backend.modules.module03_lead_management.mapper.LeadMapper;
import com.crm.backend.modules.module03_lead_management.repository.LeadRepository;
import com.crm.backend.modules.module03_lead_management.repository.LeadSourceRepository;
import com.crm.backend.modules.module15_notification_management.entity.NotificationType;
import com.crm.backend.modules.module15_notification_management.event.CrmNotificationEvent;
import com.crm.backend.modules.module19_workflow_automation.entity.WorkflowTriggerType;
import com.crm.backend.modules.module19_workflow_automation.service.WorkflowEngineService;
import com.crm.backend.security.principal.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
@RequiredArgsConstructor
public class LeadService {

    private final LeadRepository leadRepository;
    private final LeadSourceRepository leadSourceRepository;
    private final UserRepository userRepository;
    private final LeadAssignmentService leadAssignmentService;
    private final LeadMapper leadMapper;
    private final AuditLogService auditLogService;
    private final ApplicationEventPublisher eventPublisher;
    private final WorkflowEngineService workflowEngineService;

    @Transactional
    public LeadResponse createLead(CreateLeadRequest request, CustomUserDetails actor, String ipAddress) {
        String email = trimLowerOrNull(request.getEmail());
        String phone = trimOrNull(request.getPhone());

        validateNoDuplicateForCreate(email, phone);

        User actorUser = userRepository.findById(actor.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));

        LeadSource source = resolveSource(request.getSourceId());
        User assignee = resolveAssignee(request.getAssignedToId(), actorUser);

        Lead lead = new Lead();
        lead.setFirstName(request.getFirstName().trim());
        lead.setLastName(request.getLastName().trim());
        lead.setEmail(email);
        lead.setPhone(phone);
        lead.setCompanyName(trimOrNull(request.getCompanyName()));
        lead.setJobTitle(trimOrNull(request.getJobTitle()));
        lead.setSource(source);
        lead.setStatus(LeadStatus.NEW);
        lead.setPriority(request.getPriority() != null ? request.getPriority() : LeadPriority.MEDIUM);
        lead.setAssignedTo(assignee);
        lead.setCreatedBy(actorUser);
        lead.setNotes(trimOrNull(request.getNotes()));
        lead.setIsArchived(false);

        Lead saved = leadRepository.save(lead);

        if (assignee != null) {
            leadAssignmentService.recordAssignment(saved, null, assignee, actorUser, "Initial assignment");
            if (!assignee.getId().equals(actorUser.getId())) {
                eventPublisher.publishEvent(new CrmNotificationEvent(
                        assignee.getId(),
                        "New Lead Assigned",
                        actorUser.getFullName() + " assigned lead " + saved.getFullName() + " to you",
                        NotificationType.LEAD_ASSIGNED,
                        "Lead",
                        saved.getId()
                ));
            }
        }

        workflowEngineService.evaluate(
                WorkflowTriggerType.LEAD_CREATED,
                "Lead",
                saved.getId(),
                Map.of(
                        "status", saved.getStatus().name(),
                        "priority", saved.getPriority().name(),
                        "source", source != null ? source.getName() : ""
                )
        );

        auditLogService.log(
                actorUser,
                "LEAD_CREATED",
                "Lead",
                saved.getId(),
                "{\"name\":\"" + saved.getFullName() + "\"}",
                ipAddress
        );

        return leadMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public PagedResponse<LeadResponse> listLeads(
            String search,
            LeadStatus status,
            LeadPriority priority,
            Long sourceId,
            Long assignedToId,
            Boolean archived,
            Pageable pageable,
            CustomUserDetails actor
    ) {
        Long effectiveAssignedToId = assignedToId;
        if (actor.getRoleName() == RoleName.EMPLOYEE) {
            effectiveAssignedToId = actor.getId();
        }

        Boolean effectiveArchived = archived != null ? archived : Boolean.FALSE;
        String normalizedSearch = trimOrNull(search);
        boolean excludeSuperAdmin = actor.getRoleName() != RoleName.SUPER_ADMIN;

        Page<LeadResponse> page = leadRepository
                .searchLeads(normalizedSearch, status, priority, sourceId, effectiveAssignedToId, effectiveArchived, excludeSuperAdmin, pageable)
                .map(leadMapper::toResponse);

        return PagedResponse.from(page);
    }

    @Transactional(readOnly = true)
    public LeadResponse getLeadById(Long id, CustomUserDetails actor) {
        Lead lead = leadRepository.findByIdWithDetails(id)
                .orElseThrow(() -> CrmException.notFound("Lead not found with id: " + id));
        assertCanAccessLead(actor, lead);
        return leadMapper.toResponse(lead);
    }

    @Transactional
    public LeadResponse updateLead(
            Long id,
            UpdateLeadRequest request,
            CustomUserDetails actor,
            String ipAddress
    ) {
        Lead lead = leadRepository.findByIdWithDetails(id)
                .orElseThrow(() -> CrmException.notFound("Lead not found with id: " + id));
        assertCanAccessLead(actor, lead);

        String email = trimLowerOrNull(request.getEmail());
        String phone = trimOrNull(request.getPhone());
        validateNoDuplicateForUpdate(email, phone, id);

        User actorUser = userRepository.findById(actor.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));

        lead.setFirstName(request.getFirstName().trim());
        lead.setLastName(request.getLastName().trim());
        lead.setEmail(email);
        lead.setPhone(phone);
        lead.setCompanyName(trimOrNull(request.getCompanyName()));
        lead.setJobTitle(trimOrNull(request.getJobTitle()));
        if (request.getSourceId() != null) {
            lead.setSource(resolveSource(request.getSourceId()));
        }
        if (request.getPriority() != null) {
            lead.setPriority(request.getPriority());
        }
        lead.setNotes(trimOrNull(request.getNotes()));

        Lead saved = leadRepository.save(lead);

        auditLogService.log(
                actorUser,
                "LEAD_UPDATED",
                "Lead",
                saved.getId(),
                "{\"name\":\"" + saved.getFullName() + "\"}",
                ipAddress
        );

        return leadMapper.toResponse(saved);
    }

    @Transactional
    public LeadResponse updateStatus(
            Long id,
            LeadStatus newStatus,
            CustomUserDetails actor,
            String ipAddress
    ) {
        Lead lead = leadRepository.findByIdWithDetails(id)
                .orElseThrow(() -> CrmException.notFound("Lead not found with id: " + id));
        assertCanAccessLead(actor, lead);

        if (lead.getStatus() == LeadStatus.CONVERTED) {
            throw CrmException.badRequest("Converted leads cannot change status");
        }
        if (newStatus == LeadStatus.CONVERTED) {
            throw CrmException.badRequest("Use POST /api/v1/leads/{id}/convert to convert a lead");
        }

        User actorUser = userRepository.findById(actor.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));

        LeadStatus oldStatus = lead.getStatus();
        lead.setStatus(newStatus);
        Lead saved = leadRepository.save(lead);

        workflowEngineService.evaluate(
                WorkflowTriggerType.LEAD_STATUS_CHANGED,
                "Lead",
                saved.getId(),
                Map.of(
                        "status", newStatus.name(),
                        "previousStatus", oldStatus.name(),
                        "priority", saved.getPriority().name()
                )
        );

        auditLogService.log(
                actorUser,
                "LEAD_STATUS_UPDATED",
                "Lead",
                saved.getId(),
                "{\"from\":\"" + oldStatus + "\",\"to\":\"" + newStatus + "\"}",
                ipAddress
        );

        return leadMapper.toResponse(saved);
    }

    @Transactional
    public LeadResponse archiveLead(Long id, boolean archive, CustomUserDetails actor, String ipAddress) {
        if (actor.getRoleName() == RoleName.EMPLOYEE) {
            throw CrmException.forbidden("Employees cannot archive or restore leads");
        }

        Lead lead = leadRepository.findByIdWithDetails(id)
                .orElseThrow(() -> CrmException.notFound("Lead not found with id: " + id));

        User actorUser = userRepository.findById(actor.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));

        lead.setIsArchived(archive);
        Lead saved = leadRepository.save(lead);

        auditLogService.log(
                actorUser,
                archive ? "LEAD_ARCHIVED" : "LEAD_RESTORED",
                "Lead",
                saved.getId(),
                null,
                ipAddress
        );

        return leadMapper.toResponse(saved);
    }

    public void assertCanAccessLead(CustomUserDetails actor, Lead lead) {
        if (actor.getRoleName() == RoleName.SUPER_ADMIN) {
            return;
        }
        boolean ownedBySuperAdmin = (lead.getAssignedTo() != null && lead.getAssignedTo().getRoleName() == RoleName.SUPER_ADMIN)
                || (lead.getAssignedTo() == null && lead.getCreatedBy() != null && lead.getCreatedBy().getRoleName() == RoleName.SUPER_ADMIN);
        if (ownedBySuperAdmin) {
            throw CrmException.forbidden("Super Admin leads are restricted to Super Admin");
        }
        if (actor.getRoleName() == RoleName.ADMIN || actor.getRoleName() == RoleName.TEAM_LEAD) {
            return;
        }
        boolean isAssignee = lead.getAssignedTo() != null && actor.getId().equals(lead.getAssignedTo().getId());
        boolean isCreator = lead.getCreatedBy() != null && actor.getId().equals(lead.getCreatedBy().getId());
        if (!isAssignee && !isCreator) {
            throw CrmException.forbidden("You do not have permission to access this lead");
        }
    }

    private void validateNoDuplicateForCreate(String email, String phone) {
        if (email != null && leadRepository.existsByEmailIgnoreCaseAndIsArchivedFalse(email)) {
            throw CrmException.conflict("An active lead with email '" + email + "' already exists");
        }
        if (phone != null && leadRepository.existsByPhoneAndIsArchivedFalse(phone)) {
            throw CrmException.conflict("An active lead with phone '" + phone + "' already exists");
        }
    }

    private void validateNoDuplicateForUpdate(String email, String phone, Long leadId) {
        if (email != null && leadRepository.existsByEmailIgnoreCaseAndIdNotAndIsArchivedFalse(email, leadId)) {
            throw CrmException.conflict("Another active lead with email '" + email + "' already exists");
        }
        if (phone != null && leadRepository.existsByPhoneAndIdNotAndIsArchivedFalse(phone, leadId)) {
            throw CrmException.conflict("Another active lead with phone '" + phone + "' already exists");
        }
    }

    private LeadSource resolveSource(Long sourceId) {
        if (sourceId == null) {
            return null;
        }
        return leadSourceRepository.findById(sourceId)
                .orElseThrow(() -> CrmException.notFound("Lead source not found with id: " + sourceId));
    }

    private User resolveAssignee(Long assignedToId, User actorUser) {
        if (assignedToId == null) {
            return actorUser;
        }
        User assignee = userRepository.findByIdWithDetails(assignedToId)
                .orElseThrow(() -> CrmException.notFound("Assignee user not found with id: " + assignedToId));
        if (actorUser.getRoleName() != RoleName.SUPER_ADMIN && assignee.getRoleName() == RoleName.SUPER_ADMIN) {
            throw CrmException.forbidden("You cannot assign leads to a Super Admin");
        }
        if (!Boolean.TRUE.equals(assignee.getIsActive())) {
            throw CrmException.badRequest("Cannot assign lead to a deactivated user");
        }
        return assignee;
    }

    private String trimOrNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }

    private String trimLowerOrNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim().toLowerCase();
    }
}