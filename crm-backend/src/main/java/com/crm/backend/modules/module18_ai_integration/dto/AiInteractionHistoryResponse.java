package com.crm.backend.modules.module18_ai_integration.dto;

import com.crm.backend.modules.module18_ai_integration.entity.AiFeatureType;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
public class AiInteractionHistoryResponse {

    private final Long id;
    private final AiFeatureType featureType;
    private final String entityType;
    private final Long entityId;
    private final String promptText;
    private final String responseText;
    private final String providerMode;
    private final Instant createdAt;
}
