package com.crm.backend.modules.module18_ai_integration.dto;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
public class SummaryResponse {

    private final String entityType;
    private final Long entityId;
    private final String title;
    private final String summary;
    private final List<String> keyPoints;
    private final List<String> actionItems;
    private final String providerMode;
}
