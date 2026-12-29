package com.crm.backend.modules.module10_communication_webhooks.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class CommunicationSummaryResponse {

    private final long totalMessages;
    private final long outboundCount;
    private final long inboundCount;
    private final long deliveredOrReadCount;
    private final long failedCount;
    private final long whatsappCount;
    private final long emailCount;
    private final long smsCount;
    private final long phoneCount;
    private final String gatewayMode;
}
