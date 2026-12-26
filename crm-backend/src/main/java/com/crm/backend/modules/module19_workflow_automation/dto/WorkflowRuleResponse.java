package com.crm.backend.modules.module19_workflow_automation.dto;

import com.crm.backend.modules.module19_workflow_automation.entity.WorkflowActionType;
import com.crm.backend.modules.module19_workflow_automation.entity.WorkflowTriggerType;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
public class WorkflowRuleResponse {

    private final Long id;
    private final String name;
    private final String description;
    private final WorkflowTriggerType triggerType;
    private final String conditionField;
    private final String conditionValue;
    private final WorkflowActionType actionType;
    private final Long actionTargetUserId;
    private final String actionTargetUserName;
    private final String actionMessage;
    private final Boolean isActive;
    private final Long createdById;
    private final String createdByName;
    private final Instant createdAt;
    private final Instant updatedAt;
}