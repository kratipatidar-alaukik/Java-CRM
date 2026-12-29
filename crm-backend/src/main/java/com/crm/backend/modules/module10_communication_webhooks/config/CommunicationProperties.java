package com.crm.backend.modules.module10_communication_webhooks.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "app.communications")
public class CommunicationProperties {

    private String mode = "MOCK";
    private String webhookSecret = "crm-dev-webhook-secret";
    private String defaultSenderEmail = "crm@enterprise.local";
    private String defaultSenderPhone = "+15550100999";
    private WhatsAppProperties whatsapp = new WhatsAppProperties();
    private TwilioProperties twilio = new TwilioProperties();
    private CallMeBotProperties callmebot = new CallMeBotProperties();
    private EmailProperties email = new EmailProperties();

    public boolean isLiveMode() {
        return "LIVE".equalsIgnoreCase(mode != null ? mode.trim() : "");
    }

    public boolean isWhatsAppLiveReady() {
        return isLiveMode()
                && whatsapp != null
                && whatsapp.isEnabled()
                && isRealValue(whatsapp.getPhoneNumberId(), "YOUR_META_")
                && isRealValue(whatsapp.getAccessToken(), "YOUR_META_");
    }

    public boolean isTwilioWhatsAppLiveReady() {
        return isLiveMode()
                && twilio != null
                && twilio.isEnabled()
                && isRealValue(twilio.getAccountSid(), "YOUR_TWILIO_")
                && isRealValue(twilio.getAuthToken(), "YOUR_TWILIO_");
    }

    public boolean isCallMeBotLiveReady() {
        return isLiveMode()
                && callmebot != null
                && callmebot.isEnabled()
                && isRealValue(callmebot.getApiKey(), "YOUR_CALLMEBOT_");
    }

    public boolean isEmailLiveReady(String smtpHost, String smtpUsername, String smtpPassword) {
        return isLiveMode()
                && email != null
                && email.isEnabled()
                && isRealValue(smtpHost, "YOUR_")
                && isRealValue(smtpUsername, "YOUR_")
                && isRealValue(smtpPassword, "YOUR_");
    }

    public String resolveFromEmail(String smtpUsername) {
        String configured = email != null ? email.getFromAddress() : null;
        if (configured != null) {
            String trimmed = configured.trim();
            if (!trimmed.isEmpty()
                    && !trimmed.startsWith("YOUR_")
                    && !"crm@enterprise.local".equalsIgnoreCase(trimmed)) {
                return trimmed;
            }
        }
        if (smtpUsername != null) {
            String trimmedUser = smtpUsername.trim();
            if (trimmedUser.contains("@") && !trimmedUser.startsWith("YOUR_")) {
                return trimmedUser;
            }
        }
        return defaultSenderEmail != null && !defaultSenderEmail.trim().isEmpty()
                ? defaultSenderEmail.trim()
                : "crm@enterprise.local";
    }

    public String resolveFromName() {
        String configured = email != null ? email.getFromName() : null;
        return configured != null && !configured.trim().isEmpty() ? configured.trim() : "Enterprise CRM";
    }

    private boolean isRealValue(String value, String placeholderPrefix) {
        if (value == null) return false;
        String trimmed = value.trim();
        return !trimmed.isEmpty() && !trimmed.startsWith(placeholderPrefix);
    }

    @Getter
    @Setter
    public static class WhatsAppProperties {
        private boolean enabled = false;
        private String apiVersion = "v21.0";
        private String baseUrl = "https://graph.facebook.com";
        private String phoneNumberId = "";
        private String accessToken = "";
        private String verifyToken = "crm-wa-verify-token";
        private String appSecret = "";
        private int timeoutSeconds = 12;
    }

    @Getter
    @Setter
    public static class TwilioProperties {
        private boolean enabled = false;
        private String baseUrl = "https://api.twilio.com";
        private String accountSid = "";
        private String authToken = "";
        private String whatsappFrom = "whatsapp:+14155238886";
        private String defaultContentSid = "";
        private String statusCallbackUrl = "";
        private int timeoutSeconds = 12;
    }

    @Getter
    @Setter
    public static class CallMeBotProperties {
        private boolean enabled = false;
        private String baseUrl = "https://api.callmebot.com/whatsapp.php";
        private String apiKey = "";
        private int timeoutSeconds = 15;
    }

    @Getter
    @Setter
    public static class EmailProperties {
        private boolean enabled = false;
        private String fromAddress = "crm@enterprise.local";
        private String fromName = "Enterprise CRM";
        private String replyTo = "";
    }
}
