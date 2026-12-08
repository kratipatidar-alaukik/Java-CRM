package com.crm.backend.modules.module19_workflow_automation.service;

import com.crm.backend.common.dto.PagedResponse;
import com.crm.backend.common.exception.CrmException;
import com.crm.backend.modules.module01_auth_user_management.entity.User;
import com.crm.backend.modules.module01_auth_user_management.repository.UserRepository;
import com.crm.backend.modules.module01_auth_user_management.service.AuditLogService;
import com.crm.backend.modules.module19_workflow_automation.dto.WorkflowExecutionLogResponse;
import com.crm.backend.modules.module19_workflow_automation.dto.WorkflowRuleRequest;
import com.crm.backend.modules.module19_workflow_automation.dto.WorkflowRuleResponse;
import com.crm.backend.modules.module19_workflow_automation.entity.WorkflowActionType;
import com.crm.backend.modules.module19_workflow_automation.entity.WorkflowExecutionLog;
import com.crm.backend.modules.module19_workflow_automation.entity.WorkflowRule;
import com.crm.backend.modules.module19_workflow_automation.entity.WorkflowTriggerType;
import com.crm.backend.modules.module19_workflow_automation.mapper.WorkflowMapper;
import com.crm.backend.modules.module19_workflow_automation.repository.WorkflowExecutionLogRepository;
import com.crm.backend.modules.module19_workflow_automation.repository.WorkflowRuleRepository;
import com.crm.backend.security.principal.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class WorkflowService {

    private final WorkflowRuleRepository ruleRepository;
    private final WorkflowExecutionLogRepository logRepository;
    private final UserRepository userRepository;
    private final WorkflowEngineService workflowEngineService;
    private final WorkflowMapper workflowMapper;
    private final AuditLogService auditLogService;

    @Transactional
    public WorkflowRuleResponse createRule(
            WorkflowRuleRequest request,
            CustomUserDetails actor,
            String ipAddress
    ) {
        User actorUser = userRepository.findById(actor.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));

        WorkflowRule rule = new WorkflowRule();
        rule.setCreatedBy(actorUser);
        applyRequest(rule, request);

        WorkflowRule saved = ruleRepository.save(rule);

        auditLogService.log(
                actorUser,
                "WORKFLOW_RULE_CREATED",
                "WorkflowRule",
                saved.getId(),
                "{\"name\":\"" + saved.getName() + "\"}",
                ipAddress
        );

        return workflowMapper.toRuleResponse(saved);
    }

    @Transactional(readOnly = true)
    public PagedResponse<WorkflowRuleResponse> listRules(
            WorkflowTriggerType triggerType,
            Boolean activeOnly,
            Pageable pageable
    ) {
        Page<WorkflowRuleResponse> page = ruleRepository
                .searchRules(triggerType, activeOnly, pageable)
                .map(workflowMapper::toRuleResponse);
        return PagedResponse.from(page);
    }

    @Transactional
    public WorkflowRuleResponse updateRule(
            Long id,
            WorkflowRuleRequest request,
            CustomUserDetails actor,
            String ipAddress
    ) {
        WorkflowRule rule = ruleRepository.findByIdWithDetails(id)
                .orElseThrow(() -> CrmException.notFound("Workflow rule not found with id: " + id));

        User actorUser = userRepository.findById(actor.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));

        applyRequest(rule, request);
        WorkflowRule saved = ruleRepository.save(rule);

        auditLogService.log(
                actorUser,
                "WORKFLOW_RULE_UPDATED",
                "WorkflowRule",
                saved.getId(),
                "{\"name\":\"" + saved.getName() + "\"}",
                ipAddress
        );

        return workflowMapper.toRuleResponse(saved);
    }

    @Transactional
    public WorkflowRuleResponse toggleRule(Long id, boolean active, CustomUserDetails actor, String ipAddress) {
        WorkflowRule rule = ruleRepository.findByIdWithDetails(id)
                .orElseThrow(() -> CrmException.notFound("Workflow rule not found with id: " + id));

        User actorUser = userRepository.findById(actor.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));

        rule.setIsActive(active);
        WorkflowRule saved = ruleRepository.save(rule);

        auditLogService.log(
                actorUser,
                active ? "WORKFLOW_RULE_ENABLED" : "WORKFLOW_RULE_DISABLED",
                "WorkflowRule",
                saved.getId(),
                null,
                ipAddress
        );

        return workflowMapper.toRuleResponse(saved);
    }

    @Transactional
    public WorkflowExecutionLogResponse testExecuteRule(Long id, String entityType, Long entityId) {
        WorkflowRule rule = ruleRepository.findByIdWithDetails(id)
                .orElseThrow(() -> CrmException.notFound("Workflow rule not found with id: " + id));

        WorkflowExecutionLog executed = workflowEngineService.executeRule(
                rule,
                entityType != null ? entityType : "TestEntity",
                entityId != null ? entityId : id
        );
        return workflowMapper.toLogResponse(executed);
    }

    @Transactional(readOnly = true)
    public PagedResponse<WorkflowExecutionLogResponse> listExecutionLogs(Long ruleId, Pageable pageable) {
        Page<WorkflowExecutionLogResponse> page = logRepository
                .searchLogs(ruleId, pageable)
                .map(workflowMapper::toLogResponse);
        return PagedResponse.from(page);
    }

    private void applyRequest(WorkflowRule rule, WorkflowRuleRequest request) {
        User targetUser = null;
        if (request.getActionTargetUserId() != null) {
            targetUser = userRepository.findById(request.getActionTargetUserId())
                    .orElseThrow(() -> CrmException.notFound(
                            "Target user not found with id: " + request.getActionTargetUserId()
                    ));
        } else if (request.getActionType() == WorkflowActionType.SEND_NOTIFICATION) {
            targetUser = rule.getCreatedBy();
        }

        rule.setName(request.getName().trim());
        rule.setDescription(trimOrNull(request.getDescription()));
        rule.setTriggerType(request.getTriggerType());
        rule.setConditionField(trimOrNull(request.getConditionField()));
        rule.setConditionValue(trimOrNull(request.getConditionValue()));
        rule.setActionType(request.getActionType());
        rule.setActionTargetUser(targetUser);
        rule.setActionMessage(trimOrNull(request.getActionMessage()));
        if (request.getIsActive() != null) {
            rule.setIsActive(request.getIsActive());
        }
    }

    private String trimOrNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}