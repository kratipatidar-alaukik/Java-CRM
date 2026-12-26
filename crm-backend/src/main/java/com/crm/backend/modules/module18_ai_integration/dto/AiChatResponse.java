package com.crm.backend.modules.module18_ai_integration.dto;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
public class AiChatResponse {

    private final String answer;
    private final String scopeApplied;
    private final String providerMode;
    private final List<String> suggestions;
}
