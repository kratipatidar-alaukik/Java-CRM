package com.crm.backend.modules.module02_dashboard.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class GlobalSearchResultResponse {

    private final String entityType;
    private final Long id;
    private final String title;
    private final String subtitle;
    private final String badge;
    private final String route;
    private final String searchTerm;
}
