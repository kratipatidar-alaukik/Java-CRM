package com.crm.backend.modules.module10_communication_webhooks.gateway;

import com.crm.backend.modules.module10_communication_webhooks.entity.DeliveryStatus;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
public class GatewayDispatchResult {

    private final boolean success;
    private final DeliveryStatus status;
    private final String providerMessageId;
    private final String errorMessage;
    private final Instant dispatchedAt;
}
