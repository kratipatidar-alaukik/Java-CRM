package com.crm.backend.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Getter
@Setter
@Configuration
@ConfigurationProperties(prefix = "app.ai")
public class AiProperties {

    private boolean enabled = true;
    private String geminiApiKey = "";
    private String geminiModel = "gemini-2.0-flash";
    private String geminiBaseUrl = "https://generativelanguage.googleapis.com/v1beta/models";
    private int timeoutSeconds = 12;

    public boolean hasLiveGeminiKey() {
        return enabled && geminiApiKey != null && !geminiApiKey.isBlank();
    }
}
