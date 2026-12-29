package com.crm.backend.modules.module10_communication_webhooks.gateway;

import com.crm.backend.modules.module10_communication_webhooks.config.CommunicationProperties;
import com.crm.backend.modules.module10_communication_webhooks.entity.CommunicationChannel;
import com.crm.backend.modules.module10_communication_webhooks.entity.CommunicationMessage;
import com.crm.backend.modules.module10_communication_webhooks.entity.DeliveryStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;

/**
 * Local/offline communication gateway implementation matching the SRS MockCommunicationGateway fallback strategy.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MockCommunicationGateway implements CommunicationGateway {

    private final CommunicationProperties properties;

    @Override
    public String modeName() {
        String configured = properties.getMode();
        return (configured == null || configured.isBlank()) ? "MOCK" : configured.trim().toUpperCase();
    }

    @Override
    public GatewayDispatchResult send(CommunicationMessage message) {
        String prefix = switch (message.getChannel()) {
            case WHATSAPP -> "MOCK-WA";
            case EMAIL -> "MOCK-EMAIL";
            case SMS -> "MOCK-SMS";
            case PHONE -> "MOCK-CALL";
        };
        String providerId = prefix + "-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase();
        DeliveryStatus status = message.getChannel() == CommunicationChannel.PHONE
                ? DeliveryStatus.DELIVERED
                : DeliveryStatus.SENT;

        log.info("[{}] Dispatched {} message to {} (providerMessageId={})",
                modeName(), message.getChannel(), message.getRecipientAddress(), providerId);

        return GatewayDispatchResult.builder()
                .success(true)
                .status(status)
                .providerMessageId(providerId)
                .dispatchedAt(Instant.now())
                .build();
    }
}
