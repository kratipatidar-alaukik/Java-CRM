package com.crm.backend.modules.module18_ai_integration.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class AiChatRequest {

    @NotBlank(message = "Message is required")
    @Size(max = 2000, message = "Message cannot exceed 2000 characters")
    private String message;

    @Size(max = 500, message = "Context hint cannot exceed 500 characters")
    private String context;

    private List<String> excludeQuestions;
}
