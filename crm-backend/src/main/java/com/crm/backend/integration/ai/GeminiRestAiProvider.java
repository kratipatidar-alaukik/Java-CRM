package com.crm.backend.integration.ai;

import com.crm.backend.config.AiProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
@RequiredArgsConstructor
public class GeminiRestAiProvider implements AiProvider {

    private final AiProperties aiProperties;
    private final Map<Integer, RestClient> restClientCache = new ConcurrentHashMap<>();

    private RestClient clientForTimeout(int timeoutMs) {
        return restClientCache.computeIfAbsent(timeoutMs, ms -> {
            SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
            requestFactory.setConnectTimeout(Duration.ofMillis(ms));
            requestFactory.setReadTimeout(Duration.ofMillis(ms));
            return RestClient.builder()
                    .requestFactory(requestFactory)
                    .build();
        });
    }

    @Override
    public Optional<String> generateText(String systemInstruction, String prompt) {
        if (!aiProperties.hasLiveGeminiKey()) {
            return Optional.empty();
        }

        try {
            int timeoutMs = Math.max(3, aiProperties.getTimeoutSeconds()) * 1000;
            RestClient client = clientForTimeout(timeoutMs);

            String url = String.format(
                    "%s/%s:generateContent?key=%s",
                    aiProperties.getGeminiBaseUrl(),
                    aiProperties.getGeminiModel(),
                    aiProperties.getGeminiApiKey().trim()
            );

            Map<String, Object> body = Map.of(
                    "systemInstruction", Map.of("parts", List.of(Map.of("text", systemInstruction))),
                    "contents", List.of(Map.of("parts", List.of(Map.of("text", prompt)))),
                    "generationConfig", Map.of("temperature", 0.35, "maxOutputTokens", 700)
            );

            @SuppressWarnings("unchecked")
            Map<String, Object> response = client.post()
                    .uri(url)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(Map.class);

            return extractText(response);
        } catch (Exception ex) {
            log.warn("Gemini API call unavailable, using deterministic CRM intelligence fallback: {}", ex.getMessage());
            return Optional.empty();
        }
    }

    @Override
    public boolean isLiveModelConfigured() {
        return aiProperties.hasLiveGeminiKey();
    }

    @Override
    public String getProviderModeLabel() {
        return isLiveModelConfigured() ? "GEMINI_LIVE" : "CRM_SMART_ENGINE";
    }

    @SuppressWarnings("unchecked")
    private Optional<String> extractText(Map<String, Object> response) {
        if (response == null) return Optional.empty();
        Object candidatesObj = response.get("candidates");
        if (!(candidatesObj instanceof List<?> candidates) || candidates.isEmpty()) {
            return Optional.empty();
        }
        Object firstCandidate = candidates.get(0);
        if (!(firstCandidate instanceof Map<?, ?> candidateMap)) {
            return Optional.empty();
        }
        Object contentObj = candidateMap.get("content");
        if (!(contentObj instanceof Map<?, ?> contentMap)) {
            return Optional.empty();
        }
        Object partsObj = contentMap.get("parts");
        if (!(partsObj instanceof List<?> parts) || parts.isEmpty()) {
            return Optional.empty();
        }
        Object firstPart = parts.get(0);
        if (!(firstPart instanceof Map<?, ?> partMap)) {
            return Optional.empty();
        }
        Object textObj = partMap.get("text");
        if (textObj instanceof String text && !text.isBlank()) {
            return Optional.of(text.trim());
        }
        return Optional.empty();
    }
}
