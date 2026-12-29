package com.crm.backend.modules.module10_communication_webhooks.gateway;

import com.crm.backend.modules.module10_communication_webhooks.config.CommunicationProperties;
import com.crm.backend.modules.module10_communication_webhooks.entity.CommunicationMessage;
import com.crm.backend.modules.module10_communication_webhooks.entity.DeliveryStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Dispatches outbound WhatsApp notifications via the free CallMeBot WhatsApp API
 * (personal testing/demo alerts to the WhatsApp number paired with the CallMeBot API key).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CallMeBotWhatsAppGateway implements CommunicationGateway {

    private final CommunicationProperties properties;
    private final Map<Long, HttpClient> httpClientCache = new ConcurrentHashMap<>();

    private HttpClient clientForTimeout(Duration timeout) {
        return httpClientCache.computeIfAbsent(timeout.toMillis(), ms ->
                HttpClient.newBuilder().connectTimeout(Duration.ofMillis(ms)).build()
        );
    }

    @Override
    public String modeName() {
        return "LIVE_CALLMEBOT_WHATSAPP";
    }

    @Override
    public GatewayDispatchResult send(CommunicationMessage message) {
        CommunicationProperties.CallMeBotProperties cmb = properties.getCallmebot();
        String digits = message.getRecipientAddress() != null
                ? message.getRecipientAddress().replaceAll("[^0-9]", "")
                : "";
        if (digits.isBlank()) {
            return GatewayDispatchResult.builder()
                    .success(false)
                    .status(DeliveryStatus.FAILED)
                    .errorMessage("Invalid WhatsApp phone number: " + message.getRecipientAddress())
                    .dispatchedAt(Instant.now())
                    .build();
        }

        String normalizedPhone = "+" + digits;
        String baseUrl = cmb.getBaseUrl().trim();
        String separator = baseUrl.contains("?") ? "&" : "?";
        String requestUrl = baseUrl + separator
                + "phone=" + urlEncode(normalizedPhone)
                + "&text=" + urlEncode(message.getBody())
                + "&apikey=" + urlEncode(cmb.getApiKey().trim());

        try {
            Duration timeout = Duration.ofSeconds(Math.max(5, cmb.getTimeoutSeconds()));
            HttpClient client = clientForTimeout(timeout);
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(requestUrl))
                    .timeout(timeout)
                    .GET()
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            String responseBody = response.body() != null ? response.body().trim() : "";
            String lower = responseBody.toLowerCase(Locale.ROOT);

            boolean apiRejected = lower.contains("apikey is invalid")
                    || lower.contains("error")
                    || lower.contains("not found")
                    || lower.contains("not registered")
                    || response.statusCode() < 200
                    || response.statusCode() >= 300;

            if (!apiRejected) {
                String providerId = "CMB-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase(Locale.ROOT);
                log.info("[LIVE_CALLMEBOT_WHATSAPP] Queued message to {} (id={})", normalizedPhone, providerId);
                return GatewayDispatchResult.builder()
                        .success(true)
                        .status(DeliveryStatus.SENT)
                        .providerMessageId(providerId)
                        .dispatchedAt(Instant.now())
                        .build();
            }

            String cleaned = responseBody.replaceAll("<[^>]+>", " ").replaceAll("\\s+", " ").trim();
            if (cleaned.isBlank()) {
                cleaned = "CallMeBot API returned HTTP " + response.statusCode();
            }
            log.warn("[LIVE_CALLMEBOT_WHATSAPP] Dispatch failed (HTTP {}): {}", response.statusCode(), cleaned);
            return GatewayDispatchResult.builder()
                    .success(false)
                    .status(DeliveryStatus.FAILED)
                    .errorMessage(cleaned.length() > 480 ? cleaned.substring(0, 480) : cleaned)
                    .dispatchedAt(Instant.now())
                    .build();
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            return GatewayDispatchResult.builder()
                    .success(false)
                    .status(DeliveryStatus.FAILED)
                    .errorMessage("CallMeBot API request interrupted")
                    .dispatchedAt(Instant.now())
                    .build();
        } catch (Exception ex) {
            log.error("[LIVE_CALLMEBOT_WHATSAPP] Transport error dispatching to {}: {}", normalizedPhone, ex.getMessage());
            String msg = "CallMeBot API error: " + ex.getMessage();
            return GatewayDispatchResult.builder()
                    .success(false)
                    .status(DeliveryStatus.FAILED)
                    .errorMessage(msg.length() > 480 ? msg.substring(0, 480) : msg)
                    .dispatchedAt(Instant.now())
                    .build();
        }
    }

    private String urlEncode(String val) {
        return URLEncoder.encode(val != null ? val : "", StandardCharsets.UTF_8);
    }
}
