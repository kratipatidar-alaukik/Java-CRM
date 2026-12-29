package com.crm.backend.modules.module17_settings_audit_security.dto;

import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
public class CompanySettingsResponse {

    private final Long id;
    private final String companyName;
    private final String legalName;
    private final String defaultCurrency;
    private final String defaultTimezone;
    private final String dateFormat;
    private final Integer fiscalYearStartMonth;
    private final String supportEmail;
    private final String adminNotificationEmail;
    private final String websiteUrl;
    private final Long updatedById;
    private final String updatedByName;
    private final Instant updatedAt;
}