package com.crm.backend.modules.module05_company_management.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class CompanySummaryResponse {

    private final Long id;
    private final String name;
    private final String industry;
}