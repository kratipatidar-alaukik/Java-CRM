package com.crm.backend.modules.module10_communication_webhooks.gateway;

import com.crm.backend.modules.module10_communication_webhooks.config.CommunicationProperties;
import com.crm.backend.modules.module10_communication_webhooks.entity.CommunicationChannel;
import com.crm.backend.modules.module10_communication_webhooks.entity.CommunicationMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;

/**
 * Primary gateway router: selects CallMeBot, Twilio, or Meta Cloud API when enabled in LIVE mode,
 * falling back cleanly to {@link MockCommunicationGateway}.
 */
@Primary
@Service
@RequiredArgsConstructor
public class RoutingCommunicationGateway implements CommunicationGateway {

    private final CommunicationProperties properties;
    private final CallMeBotWhatsAppGateway callMeBotWhatsAppGateway;
    private final TwilioWhatsAppGateway twilioWhatsAppGateway;
    private final WhatsAppCloudGateway whatsAppCloudGateway;
    private final MockCommunicationGateway mockCommunicationGateway;

    @Override
    public String modeName() {
        if (properties.isCallMeBotLiveReady()) {
            return callMeBotWhatsAppGateway.modeName();
        }
        if (properties.isTwilioWhatsAppLiveReady()) {
            return twilioWhatsAppGateway.modeName();
        }
        if (properties.isWhatsAppLiveReady()) {
            return whatsAppCloudGateway.modeName();
        }
        return mockCommunicationGateway.modeName();
    }

    @Override
    public GatewayDispatchResult send(CommunicationMessage message) {
        return send(message, null, null);
    }

    @Override
    public GatewayDispatchResult send(
            CommunicationMessage message,
            String templateName,
            String templateLanguage
    ) {
        if (message.getChannel() == CommunicationChannel.WHATSAPP) {
            if (properties.isCallMeBotLiveReady()) {
                return callMeBotWhatsAppGateway.send(message);
            }
            if (properties.isTwilioWhatsAppLiveReady()) {
                return twilioWhatsAppGateway.send(message, templateName, templateLanguage);
            }
            if (properties.isWhatsAppLiveReady()) {
                return whatsAppCloudGateway.send(message, templateName, templateLanguage);
            }
        }
        return mockCommunicationGateway.send(message);
    }
}
