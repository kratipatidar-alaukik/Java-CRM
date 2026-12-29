package com.crm.backend.modules.module17_settings_audit_security.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CompanySettingsRequest {

    @NotBlank(message = "Company name is required")
    @Size(max = 180, message = "Company name must not exceed 180 characters")
    private String companyName;

    @Size(max = 200, message = "Legal name must not exceed 200 characters")
    private String legalName;

    @NotBlank(message = "Default currency is required")
    @Size(max = 10, message = "Currency code must not exceed 10 characters")
    private String defaultCurrency = "USD";

    @NotBlank(message = "Default timezone is required")
    @Size(max = 80, message = "Timezone must not exceed 80 characters")
    private String defaultTimezone = "UTC";

    @NotBlank(message = "Date format is required")
    @Size(max = 30, message = "Date format must not exceed 30 characters")
    private String dateFormat = "yyyy-MM-dd";

    @NotNull(message = "Fiscal year start month is required")
    @Min(value = 1, message = "Month must be between 1 and 12")
    @Max(value = 12, message = "Month must be between 1 and 12")
    private Integer fiscalYearStartMonth = 1;

    @Email(message = "Invalid support email")
    @Size(max = 180, message = "Support email must not exceed 180 characters")
    private String supportEmail;

    @Email(message = "Invalid admin notification email")
    @Size(max = 180, message = "Admin email must not exceed 180 characters")
    private String adminNotificationEmail;

    @Size(max = 255, message = "Website URL must not exceed 255 characters")
    private String websiteUrl;
}