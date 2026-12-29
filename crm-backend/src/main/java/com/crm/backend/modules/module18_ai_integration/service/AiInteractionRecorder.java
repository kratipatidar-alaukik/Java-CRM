package com.crm.backend.modules.module18_ai_integration.service;

import com.crm.backend.modules.module01_auth_user_management.entity.User;
import com.crm.backend.modules.module01_auth_user_management.repository.UserRepository;
import com.crm.backend.modules.module18_ai_integration.dto.AiInteractionHistoryResponse;
import com.crm.backend.modules.module18_ai_integration.entity.AiFeatureType;
import com.crm.backend.modules.module18_ai_integration.entity.AiInteractionLog;
import com.crm.backend.modules.module18_ai_integration.repository.AiInteractionLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AiInteractionRecorder {

    private final AiInteractionLogRepository logRepository;
    private final UserRepository userRepository;

    @Transactional
    public void record(
            Long userId,
            AiFeatureType featureType,
            String entityType,
            Long entityId,
            String promptText,
            String responseText,
            String providerMode
    ) {
        User actor = userRepository.findById(userId).orElse(null);
        if (actor == null) {
            return;
        }
        AiInteractionLog entry = new AiInteractionLog();
        entry.setUser(actor);
        entry.setFeatureType(featureType);
        entry.setEntityType(entityType);
        entry.setEntityId(entityId);
        entry.setPromptText(truncate(promptText, 4000));
        entry.setResponseText(truncate(responseText, 8000));
        entry.setProviderMode(providerMode);
        logRepository.save(entry);
    }

    @Transactional(readOnly = true)
    public List<AiInteractionHistoryResponse> getRecentHistory(Long userId, int limit) {
        int clampedLimit = Math.min(Math.max(limit, 1), 50);
        return logRepository.findByUserIdOrderByCreatedAtDesc(userId, PageRequest.of(0, clampedLimit))
                .stream()
                .map(entry -> AiInteractionHistoryResponse.builder()
                        .id(entry.getId())
                        .featureType(entry.getFeatureType())
                        .entityType(entry.getEntityType())
                        .entityId(entry.getEntityId())
                        .promptText(entry.getPromptText())
                        .responseText(entry.getResponseText())
                        .providerMode(entry.getProviderMode())
                        .createdAt(entry.getCreatedAt())
                        .build())
                .toList();
    }

    private String truncate(String text, int maxLen) {
        if (text == null) return "";
        return text.length() <= maxLen ? text : text.substring(0, maxLen);
    }
}
