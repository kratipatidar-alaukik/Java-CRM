package com.crm.backend.modules.module10_communication_webhooks.gateway;

import com.crm.backend.modules.module10_communication_webhooks.entity.CommunicationChannel;
import com.crm.backend.modules.module10_communication_webhooks.entity.CommunicationMessage;

public interface CommunicationGateway {

    String modeName();

    GatewayDispatchResult send(CommunicationMessage message);

    default GatewayDispatchResult send(
            CommunicationMessage message,
            String templateName,
            String templateLanguage
    ) {
        return send(message);
    }

    default GatewayDispatchResult sendWithAttachment(
            CommunicationMessage message,
            String attachmentName,
            byte[] attachmentBytes,
            String attachmentMimeType
    ) {
        return send(message);
    }

    default String resolveSenderAddress(CommunicationChannel channel, String fallbackAddress) {
        return fallbackAddress;
    }
}
