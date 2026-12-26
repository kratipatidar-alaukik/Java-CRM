package com.crm.backend.modules.module19_workflow_automation.mapper;

import com.crm.backend.modules.module19_workflow_automation.dto.WorkflowExecutionLogResponse;
import com.crm.backend.modules.module19_workflow_automation.dto.WorkflowRuleResponse;
import com.crm.backend.modules.module19_workflow_automation.entity.WorkflowExecutionLog;
import com.crm.backend.modules.module19_workflow_automation.entity.WorkflowRule;
import org.springframework.stereotype.Component;

@Component
public class WorkflowMapper {

    public WorkflowRuleResponse toRuleResponse(WorkflowRule rule) {
        if (rule == null) {
            return null;
        }
        return WorkflowRuleResponse.builder()
                .id(rule.getId())
                .name(rule.getName())
                .description(rule.getDescription())
                .triggerType(rule.getTriggerType())
                .conditionField(rule.getConditionField())
                .conditionValue(rule.getConditionValue())
                .actionType(rule.getActionType())
                .actionTargetUserId(rule.getActionTargetUser() != null ? rule.getActionTargetUser().getId() : null)
                .actionTargetUserName(rule.getActionTargetUser() != null ? rule.getActionTargetUser().getFullName() : null)
                .actionMessage(rule.getActionMessage())
                .isActive(rule.getIsActive())
                .createdById(rule.getCreatedBy() != null ? rule.getCreatedBy().getId() : null)
                .createdByName(rule.getCreatedBy() != null ? rule.getCreatedBy().getFullName() : null)
                .createdAt(rule.getCreatedAt())
                .updatedAt(rule.getUpdatedAt())
                .build();
    }

    public WorkflowExecutionLogResponse toLogResponse(WorkflowExecutionLog log) {
        if (log == null) {
            return null;
        }
        return WorkflowExecutionLogResponse.builder()
                .id(log.getId())
                .ruleId(log.getRule().getId())
                .ruleName(log.getRule().getName())
                .triggerType(log.getTriggerType())
                .entityType(log.getEntityType())
                .entityId(log.getEntityId())
                .status(log.getStatus())
                .details(log.getDetails())
                .executedAt(log.getExecutedAt())
                .build();
    }
}