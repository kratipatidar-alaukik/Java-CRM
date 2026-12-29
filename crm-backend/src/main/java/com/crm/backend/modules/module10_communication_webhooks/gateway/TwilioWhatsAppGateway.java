package com.crm.backend.modules.module10_communication_webhooks.gateway;

import com.crm.backend.modules.module10_communication_webhooks.config.CommunicationProperties;
import com.crm.backend.modules.module10_communication_webhooks.entity.CommunicationMessage;
import com.crm.backend.modules.module10_communication_webhooks.entity.DeliveryStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Dispatches outbound WhatsApp messages via Twilio Programmable Messaging REST API
 * (supports Free-Form Body within an active 24h chat OR Twilio ContentSid HX... templates).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TwilioWhatsAppGateway implements CommunicationGateway {

    private final CommunicationProperties properties;
    private final ObjectMapper objectMapper;
    private final Map<Long, HttpClient> httpClientCache = new ConcurrentHashMap<>();

    private HttpClient clientForTimeout(Duration timeout) {
        return httpClientCache.computeIfAbsent(timeout.toMillis(), ms ->
                HttpClient.newBuilder().connectTimeout(Duration.ofMillis(ms)).build()
        );
    }

    @Override
    public String modeName() {
        return "LIVE_TWILIO_WHATSAPP";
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
        CommunicationProperties.TwilioProperties tw = properties.getTwilio();
        String toNumber = formatWhatsAppAddress(message.getRecipientAddress());
        if (toNumber == null) {
            return GatewayDispatchResult.builder()
                    .success(false)
                    .status(DeliveryStatus.FAILED)
                    .errorMessage("Invalid WhatsApp phone number: " + message.getRecipientAddress())
                    .dispatchedAt(Instant.now())
                    .build();
        }

        String fromNumber = formatWhatsAppAddress(tw.getWhatsappFrom());
        if (fromNumber == null) {
            fromNumber = "whatsapp:+14155238886";
        }

        String baseUrl = tw.getBaseUrl().endsWith("/")
                ? tw.getBaseUrl().substring(0, tw.getBaseUrl().length() - 1)
                : tw.getBaseUrl();
        String endpoint = String.format("%s/2010-04-01/Accounts/%s/Messages.json",
                baseUrl, tw.getAccountSid().trim());

        Map<String, String> form = new LinkedHashMap<>();
        form.put("From", fromNumber);
        form.put("To", toNumber);

        String trimmedTemplate = templateName != null ? templateName.trim() : "";
        String effectiveContentSid = trimmedTemplate.startsWith("HX")
                ? trimmedTemplate
                : (tw.getDefaultContentSid() != null
                        && tw.getDefaultContentSid().trim().startsWith("HX")
                        ? tw.getDefaultContentSid().trim()
                        : "");

        if (!effectiveContentSid.isEmpty()) {
            form.put("ContentSid", effectiveContentSid);
            form.put("ContentVariables", buildContentVariablesJson(message.getBody()));
        } else {
            form.put("Body", message.getBody());
        }

        if (tw.getStatusCallbackUrl() != null && !tw.getStatusCallbackUrl().isBlank()) {
            form.put("StatusCallback", tw.getStatusCallbackUrl().trim());
        }

        String encodedForm = form.entrySet().stream()
                .map(e -> urlEncode(e.getKey()) + "=" + urlEncode(e.getValue()))
                .collect(Collectors.joining("&"));

        String basicCreds = Base64.getEncoder().encodeToString(
                (tw.getAccountSid().trim() + ":" + tw.getAuthToken().trim()).getBytes(StandardCharsets.UTF_8)
        );

        try {
            Duration timeout = Duration.ofSeconds(Math.max(3, tw.getTimeoutSeconds()));
            HttpClient client = clientForTimeout(timeout);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(endpoint))
                    .timeout(timeout)
                    .header("Authorization", "Basic " + basicCreds)
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(encodedForm))
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            JsonNode root = objectMapper.readTree(response.body());

            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                String sid = root.path("sid").asString("");
                log.info("[LIVE_TWILIO_WHATSAPP] Dispatched message to {} (sid={})", toNumber, sid);
                return GatewayDispatchResult.builder()
                        .success(true)
                        .status(DeliveryStatus.SENT)
                        .providerMessageId(sid.isBlank() ? null : sid)
                        .dispatchedAt(Instant.now())
                        .build();
            }

            String errMsg = root.path("message").asString("Twilio API returned HTTP " + response.statusCode());
            log.warn("[LIVE_TWILIO_WHATSAPP] Dispatch failed (HTTP {}): {}", response.statusCode(), errMsg);
            return GatewayDispatchResult.builder()
                    .success(false)
                    .status(DeliveryStatus.FAILED)
                    .errorMessage(truncate(errMsg, 480))
                    .dispatchedAt(Instant.now())
                    .build();
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            return GatewayDispatchResult.builder()
                    .success(false)
                    .status(DeliveryStatus.FAILED)
                    .errorMessage("Twilio API request interrupted")
                    .dispatchedAt(Instant.now())
                    .build();
        } catch (Exception ex) {
            log.error("[LIVE_TWILIO_WHATSAPP] Transport error dispatching to {}: {}", toNumber, ex.getMessage());
            return GatewayDispatchResult.builder()
                    .success(false)
                    .status(DeliveryStatus.FAILED)
                    .errorMessage(truncate("Twilio API error: " + ex.getMessage(), 480))
                    .dispatchedAt(Instant.now())
                    .build();
        }
    }

    private String buildContentVariablesJson(String body) {
        String safe = (body != null && !body.isBlank()) ? body.trim() : "Enterprise CRM notification";
        try {
            return objectMapper.writeValueAsString(Map.of("1", safe, "2", "Enterprise CRM"));
        } catch (Exception ex) {
            return "{\"1\":\"Enterprise CRM\",\"2\":\"Today\"}";
        }
    }

    private String formatWhatsAppAddress(String raw) {
        if (raw == null) return null;
        String stripped = raw.trim().replaceFirst("(?i)^whatsapp:", "");
        String digits = stripped.replaceAll("[^0-9]", "");
        if (digits.isEmpty()) return null;
        return "whatsapp:+" + digits;
    }

    private String urlEncode(String val) {
        return URLEncoder.encode(val != null ? val : "", StandardCharsets.UTF_8);
    }

    private String truncate(String text, int max) {
        if (text == null) return null;
        return text.length() <= max ? text : text.substring(0, max);
    }
}
