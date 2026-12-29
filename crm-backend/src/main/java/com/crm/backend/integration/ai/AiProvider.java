package com.crm.backend.integration.ai;

import java.util.Optional;

/**
 * Abstraction for external LLM providers (Gemini, etc.) used by Module 18.
 * Returning Optional.empty() allows services to fall back seamlessly to
 * deterministic CRM intelligence when no API key is configured.
 */
public interface AiProvider {

    Optional<String> generateText(String systemInstruction, String prompt);

    boolean isLiveModelConfigured();

    String getProviderModeLabel();
}
