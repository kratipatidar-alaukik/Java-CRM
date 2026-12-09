package com.crm.backend.modules.module09_activity_management.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ActivityCommentRequest {

    @NotBlank(message = "Comment body is required")
    @Size(max = 1500, message = "Comment must not exceed 1500 characters")
    private String body;
}