package com.crm.backend.modules.module18_ai_integration.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class EmailDraftResponse {

    private final String recipientName;
    private final String recipientEmail;
    private final String subject;
    private final String body;
    private final String disclaimer;
    private final String providerMode;
}
