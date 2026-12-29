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
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Dispatches outbound WhatsApp messages via Meta WhatsApp Business Cloud API (Graph API),
 * supporting both free-form text (24h customer-service window) and approved templates (e.g. hello_world).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WhatsAppCloudGateway implements CommunicationGateway {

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
        return "LIVE_WHATSAPP";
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
        CommunicationProperties.WhatsAppProperties wa = properties.getWhatsapp();
        String digitsRecipient = normalizePhoneDigits(message.getRecipientAddress());
        if (digitsRecipient.isBlank()) {
            return GatewayDispatchResult.builder()
                    .success(false)
                    .status(DeliveryStatus.FAILED)
                    .errorMessage("Invalid WhatsApp phone number: " + message.getRecipientAddress())
                    .dispatchedAt(Instant.now())
                    .build();
        }

        String baseUrl = wa.getBaseUrl().endsWith("/")
                ? wa.getBaseUrl().substring(0, wa.getBaseUrl().length() - 1)
                : wa.getBaseUrl();
        String endpoint = String.format("%s/%s/%s/messages",
                baseUrl, wa.getApiVersion(), wa.getPhoneNumberId().trim());

        Map<String, Object> payload;
        if (templateName != null && !templateName.isBlank()) {
            String lang = (templateLanguage != null && !templateLanguage.isBlank())
                    ? templateLanguage.trim()
                    : "en_US";
            payload = Map.of(
                    "messaging_product", "whatsapp",
                    "to", digitsRecipient,
                    "type", "template",
                    "template", Map.of(
                            "name", templateName.trim(),
                            "language", Map.of("code", lang)
                    )
            );
        } else {
            payload = Map.of(
                    "messaging_product", "whatsapp",
                    "recipient_type", "individual",
                    "to", digitsRecipient,
                    "type", "text",
                    "text", Map.of(
                            "preview_url", false,
                            "body", message.getBody()
                    )
            );
        }

        try {
            String requestBody = objectMapper.writeValueAsString(payload);
            Duration timeout = Duration.ofSeconds(Math.max(3, wa.getTimeoutSeconds()));
            HttpClient client = clientForTimeout(timeout);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(endpoint))
                    .timeout(timeout)
                    .header("Authorization", "Bearer " + wa.getAccessToken().trim())
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            JsonNode root = objectMapper.readTree(response.body());

            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                String wamid = root.path("messages").path(0).path("id").asString("");
                log.info("[LIVE_WHATSAPP] Sent message to {} (wamid={})", digitsRecipient, wamid);
                return GatewayDispatchResult.builder()
                        .success(true)
                        .status(DeliveryStatus.SENT)
                        .providerMessageId(wamid.isBlank() ? null : wamid)
                        .dispatchedAt(Instant.now())
                        .build();
            }

            String apiError = root.path("error").path("message").asString(
                    "WhatsApp Cloud API returned HTTP " + response.statusCode());
            log.warn("[LIVE_WHATSAPP] Dispatch failed (HTTP {}): {}", response.statusCode(), apiError);
            return GatewayDispatchResult.builder()
                    .success(false)
                    .status(DeliveryStatus.FAILED)
                    .errorMessage(truncate(apiError, 480))
                    .dispatchedAt(Instant.now())
                    .build();
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            return GatewayDispatchResult.builder()
                    .success(false)
                    .status(DeliveryStatus.FAILED)
                    .errorMessage("WhatsApp Cloud API request interrupted")
                    .dispatchedAt(Instant.now())
                    .build();
        } catch (Exception ex) {
            log.error("[LIVE_WHATSAPP] Transport error dispatching to {}: {}", digitsRecipient, ex.getMessage());
            return GatewayDispatchResult.builder()
                    .success(false)
                    .status(DeliveryStatus.FAILED)
                    .errorMessage(truncate("WhatsApp API error: " + ex.getMessage(), 480))
                    .dispatchedAt(Instant.now())
                    .build();
        }
    }

    private String normalizePhoneDigits(String phone) {
        return phone == null ? "" : phone.replaceAll("[^0-9]", "");
    }

    private String truncate(String text, int max) {
        if (text == null) return null;
        return text.length() <= max ? text : text.substring(0, max);
    }
}
