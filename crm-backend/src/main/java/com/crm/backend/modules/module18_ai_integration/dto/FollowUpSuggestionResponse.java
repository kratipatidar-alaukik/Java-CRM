package com.crm.backend.modules.module18_ai_integration.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class FollowUpSuggestionResponse {

    private final String entityType;
    private final Long entityId;
    private final String entityTitle;
    private final String suggestedAction;
    private final String suggestedTiming;
    private final String priority;
    private final String reasoning;
    private final String providerMode;
}
