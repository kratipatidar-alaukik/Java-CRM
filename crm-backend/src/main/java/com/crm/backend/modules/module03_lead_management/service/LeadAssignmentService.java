package com.crm.backend.modules.module03_lead_management.service;

import com.crm.backend.common.exception.CrmException;
import com.crm.backend.modules.module01_auth_user_management.entity.User;
import com.crm.backend.modules.module01_auth_user_management.repository.UserRepository;
import com.crm.backend.modules.module01_auth_user_management.service.AuditLogService;
import com.crm.backend.modules.module03_lead_management.dto.LeadAssignRequest;
import com.crm.backend.modules.module03_lead_management.dto.LeadAssignmentHistoryResponse;
import com.crm.backend.modules.module03_lead_management.dto.LeadResponse;
import com.crm.backend.modules.module03_lead_management.entity.Lead;
import com.crm.backend.modules.module03_lead_management.entity.LeadAssignmentHistory;
import com.crm.backend.modules.module03_lead_management.mapper.LeadMapper;
import com.crm.backend.modules.module03_lead_management.repository.LeadAssignmentHistoryRepository;
import com.crm.backend.modules.module03_lead_management.repository.LeadRepository;
import com.crm.backend.modules.module15_notification_management.entity.NotificationType;
import com.crm.backend.modules.module15_notification_management.event.CrmNotificationEvent;
import com.crm.backend.security.principal.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class LeadAssignmentService {

    private final LeadRepository leadRepository;
    private final LeadAssignmentHistoryRepository historyRepository;
    private final UserRepository userRepository;
    private final LeadMapper leadMapper;
    private final AuditLogService auditLogService;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public LeadResponse assignLead(
            Long leadId,
            LeadAssignRequest request,
            CustomUserDetails actor,
            String ipAddress
    ) {
        Lead lead = leadRepository.findByIdWithDetails(leadId)
                .orElseThrow(() -> CrmException.notFound("Lead not found with id: " + leadId));

        if (Boolean.TRUE.equals(lead.getIsArchived())) {
            throw CrmException.badRequest("Cannot assign an archived lead");
        }

        User newAssignee = userRepository.findByIdWithDetails(request.getAssignedToId())
                .orElseThrow(() -> CrmException.notFound("Assignee user not found with id: " + request.getAssignedToId()));

        if (!Boolean.TRUE.equals(newAssignee.getIsActive())) {
            throw CrmException.badRequest("Cannot assign lead to a deactivated user");
        }

        User actorUser = userRepository.findById(actor.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));

        User previousAssignee = lead.getAssignedTo();
        lead.setAssignedTo(newAssignee);
        Lead saved = leadRepository.save(lead);

        recordAssignment(saved, previousAssignee, newAssignee, actorUser, request.getReason());

        if (!newAssignee.getId().equals(actorUser.getId())) {
            eventPublisher.publishEvent(new CrmNotificationEvent(
                    newAssignee.getId(),
                    "Lead Assigned",
                    actorUser.getFullName() + " assigned lead " + saved.getFullName() + " to you",
                    NotificationType.LEAD_ASSIGNED,
                    "Lead",
                    saved.getId()
            ));
        }

        auditLogService.log(
                actorUser,
                previousAssignee == null ? "LEAD_ASSIGNED" : "LEAD_REASSIGNED",
                "Lead",
                saved.getId(),
                "{\"toUserId\":" + newAssignee.getId() + "}",
                ipAddress
        );

        return leadMapper.toResponse(saved);
    }

    @Transactional
    public void recordAssignment(Lead lead, User fromUser, User toUser, User assignedBy, String reason) {
        if (toUser == null) {
            return;
        }
        LeadAssignmentHistory history = LeadAssignmentHistory.create(
                lead,
                fromUser,
                toUser,
                assignedBy,
                reason
        );
        historyRepository.save(history);
    }

    @Transactional(readOnly = true)
    public List<LeadAssignmentHistoryResponse> getAssignmentHistory(Long leadId) {
        if (!leadRepository.existsById(leadId)) {
            throw CrmException.notFound("Lead not found with id: " + leadId);
        }
        return historyRepository.findByLeadIdWithUsersOrderByAssignedAtDesc(leadId).stream()
                .map(leadMapper::toAssignmentHistoryResponse)
                .toList();
    }
}