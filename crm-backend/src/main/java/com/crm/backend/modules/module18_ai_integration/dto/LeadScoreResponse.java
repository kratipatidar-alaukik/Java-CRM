package com.crm.backend.modules.module18_ai_integration.dto;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
public class LeadScoreResponse {

    private final Long leadId;
    private final String leadName;
    private final int score;
    private final String tier;
    private final List<String> factors;
    private final String recommendation;
    private final String providerMode;
}
