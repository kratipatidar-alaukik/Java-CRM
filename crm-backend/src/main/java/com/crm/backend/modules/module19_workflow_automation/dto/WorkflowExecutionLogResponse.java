package com.crm.backend.modules.module19_workflow_automation.dto;

import com.crm.backend.modules.module19_workflow_automation.entity.WorkflowTriggerType;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
public class WorkflowExecutionLogResponse {

    private final Long id;
    private final Long ruleId;
    private final String ruleName;
    private final WorkflowTriggerType triggerType;
    private final String entityType;
    private final Long entityId;
    private final String status;
    private final String details;
    private final Instant executedAt;
}