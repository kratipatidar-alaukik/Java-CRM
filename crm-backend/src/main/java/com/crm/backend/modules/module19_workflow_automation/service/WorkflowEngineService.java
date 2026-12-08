package com.crm.backend.modules.module19_workflow_automation.service;

import com.crm.backend.modules.module01_auth_user_management.service.AuditLogService;
import com.crm.backend.modules.module15_notification_management.entity.NotificationType;
import com.crm.backend.modules.module15_notification_management.event.CrmNotificationEvent;
import com.crm.backend.modules.module19_workflow_automation.entity.WorkflowExecutionLog;
import com.crm.backend.modules.module19_workflow_automation.entity.WorkflowRule;
import com.crm.backend.modules.module19_workflow_automation.entity.WorkflowTriggerType;
import com.crm.backend.modules.module19_workflow_automation.repository.WorkflowExecutionLogRepository;
import com.crm.backend.modules.module19_workflow_automation.repository.WorkflowRuleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class WorkflowEngineService {

    private final WorkflowRuleRepository ruleRepository;
    private final WorkflowExecutionLogRepository logRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final AuditLogService auditLogService;

    @Transactional
    public void evaluate(
            WorkflowTriggerType triggerType,
            String entityType,
            Long entityId,
            Map<String, String> contextFields
    ) {
        List<WorkflowRule> activeRules = ruleRepository.findActiveByTriggerType(triggerType);
        for (WorkflowRule rule : activeRules) {
            if (matchesCondition(rule, contextFields)) {
                executeRule(rule, entityType, entityId);
            }
        }
    }

    @Transactional
    public WorkflowExecutionLog executeRule(WorkflowRule rule, String entityType, Long entityId) {
        try {
            String message = rule.getActionMessage() != null && !rule.getActionMessage().isBlank()
                    ? rule.getActionMessage()
                    : "Workflow rule '" + rule.getName() + "' triggered for " + entityType + " #" + entityId;

            switch (rule.getActionType()) {
                case SEND_NOTIFICATION -> {
                    Long targetUserId = rule.getActionTargetUser() != null
                            ? rule.getActionTargetUser().getId()
                            : (rule.getCreatedBy() != null ? rule.getCreatedBy().getId() : null);
                    if (targetUserId != null) {
                        eventPublisher.publishEvent(new CrmNotificationEvent(
                                targetUserId,
                                "Workflow: " + rule.getName(),
                                message,
                                NotificationType.SYSTEM,
                                entityType,
                                entityId
                        ));
                    }
                }
                case LOG_AUDIT -> auditLogService.logSystem(
                        "WORKFLOW_" + rule.getTriggerType().name(),
                        entityType,
                        entityId,
                        "{\"rule\":\"" + rule.getName() + "\"}"
                );
            }

            return logRepository.save(WorkflowExecutionLog.create(
                    rule, entityType, entityId, "SUCCESS", message
            ));
        } catch (Exception ex) {
            log.error("Workflow rule {} execution failed: {}", rule.getId(), ex.getMessage());
            return logRepository.save(WorkflowExecutionLog.create(
                    rule, entityType, entityId, "FAILED", ex.getMessage()
            ));
        }
    }

    private boolean matchesCondition(WorkflowRule rule, Map<String, String> contextFields) {
        if (rule.getConditionField() == null || rule.getConditionField().isBlank()) {
            return true;
        }
        if (contextFields == null || !contextFields.containsKey(rule.getConditionField())) {
            return false;
        }
        String actual = contextFields.get(rule.getConditionField());
        return actual != null && actual.equalsIgnoreCase(rule.getConditionValue());
    }
}