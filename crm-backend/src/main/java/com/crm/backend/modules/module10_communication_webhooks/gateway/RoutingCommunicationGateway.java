package com.crm.backend.modules.module10_communication_webhooks.gateway;

import com.crm.backend.modules.module10_communication_webhooks.config.CommunicationProperties;
import com.crm.backend.modules.module10_communication_webhooks.entity.CommunicationChannel;
import com.crm.backend.modules.module10_communication_webhooks.entity.CommunicationMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Primary gateway router: selects CallMeBot, Twilio, Meta Cloud API, or SMTP Email when enabled in LIVE mode,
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
    private final SmtpEmailGateway smtpEmailGateway;
    private final MockCommunicationGateway mockCommunicationGateway;

    @Override
    public String modeName() {
        List<String> activeModes = new ArrayList<>();
        if (properties.isCallMeBotLiveReady()) {
            activeModes.add(callMeBotWhatsAppGateway.modeName());
        } else if (properties.isTwilioWhatsAppLiveReady()) {
            activeModes.add(twilioWhatsAppGateway.modeName());
        } else if (properties.isWhatsAppLiveReady()) {
            activeModes.add(whatsAppCloudGateway.modeName());
        }

        if (smtpEmailGateway.isReady()) {
            activeModes.add(smtpEmailGateway.modeName());
        }

        return activeModes.isEmpty()
                ? mockCommunicationGateway.modeName()
                : String.join(" + ", activeModes);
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
        if (message.getChannel() == CommunicationChannel.EMAIL && smtpEmailGateway.isReady()) {
            return smtpEmailGateway.send(message, templateName, templateLanguage);
        }
        return mockCommunicationGateway.send(message);
    }

    @Override
    public GatewayDispatchResult sendWithAttachment(
            CommunicationMessage message,
            String attachmentName,
            byte[] attachmentBytes,
            String attachmentMimeType
    ) {
        if (message.getChannel() == CommunicationChannel.EMAIL && smtpEmailGateway.isReady()) {
            return smtpEmailGateway.sendWithAttachment(message, attachmentName, attachmentBytes, attachmentMimeType);
        }
        return mockCommunicationGateway.sendWithAttachment(message, attachmentName, attachmentBytes, attachmentMimeType);
    }

    @Override
    public String resolveSenderAddress(CommunicationChannel channel, String fallbackAddress) {
        if (channel == CommunicationChannel.EMAIL && smtpEmailGateway.isReady()) {
            return smtpEmailGateway.resolveSenderAddress(channel, fallbackAddress);
        }
        return fallbackAddress;
    }
}
