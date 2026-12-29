package com.crm.backend.modules.module19_workflow_automation.dto;

import com.crm.backend.modules.module19_workflow_automation.entity.WorkflowActionType;
import com.crm.backend.modules.module19_workflow_automation.entity.WorkflowTriggerType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class WorkflowRuleRequest {

    @NotBlank(message = "Rule name is required")
    @Size(max = 150, message = "Rule name must not exceed 150 characters")
    private String name;

    @Size(max = 500, message = "Description must not exceed 500 characters")
    private String description;

    @NotNull(message = "Trigger type is required")
    private WorkflowTriggerType triggerType;

    @Size(max = 60, message = "Condition field must not exceed 60 characters")
    private String conditionField;

    @Size(max = 150, message = "Condition value must not exceed 150 characters")
    private String conditionValue;

    @NotNull(message = "Action type is required")
    private WorkflowActionType actionType;

    private Long actionTargetUserId;

    @Size(max = 500, message = "Action message must not exceed 500 characters")
    private String actionMessage;

    private Boolean isActive = true;
}