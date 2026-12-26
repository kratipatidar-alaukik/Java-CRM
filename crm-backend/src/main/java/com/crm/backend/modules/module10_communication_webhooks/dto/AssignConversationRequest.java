package com.crm.backend.modules.module10_communication_webhooks.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AssignConversationRequest {

    @NotNull(message = "Assignee user ID is required")
    private Long assignedToId;
}
