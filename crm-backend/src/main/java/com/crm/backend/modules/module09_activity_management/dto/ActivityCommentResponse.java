package com.crm.backend.modules.module09_activity_management.dto;

import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
public class ActivityCommentResponse {

    private final Long id;
    private final Long activityId;
    private final Long authorId;
    private final String authorName;
    private final String body;
    private final Instant createdAt;
    private final Instant updatedAt;
}