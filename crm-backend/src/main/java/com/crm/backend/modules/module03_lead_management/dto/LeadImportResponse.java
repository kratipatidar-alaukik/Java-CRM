package com.crm.backend.modules.module03_lead_management.dto;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
public class LeadImportResponse {

    private final int totalRows;
    private final int importedCount;
    private final int skippedDuplicateCount;
    private final int failedCount;
    private final List<String> errors;
}