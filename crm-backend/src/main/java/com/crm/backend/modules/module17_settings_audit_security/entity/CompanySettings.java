package com.crm.backend.modules.module17_settings_audit_security.entity;

import com.crm.backend.common.entity.BaseEntity;
import com.crm.backend.modules.module01_auth_user_management.entity.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "company_settings")
public class CompanySettings extends BaseEntity {

    @Column(name = "company_name", nullable = false, length = 180)
    private String companyName = "CRM Enterprise Inc.";

    @Column(name = "legal_name", length = 200)
    private String legalName;

    @Column(name = "default_currency", nullable = false, length = 10)
    private String defaultCurrency = "USD";

    @Column(name = "default_timezone", nullable = false, length = 80)
    private String defaultTimezone = "UTC";

    @Column(name = "date_format", nullable = false, length = 30)
    private String dateFormat = "yyyy-MM-dd";

    @Column(name = "fiscal_year_start_month", nullable = false)
    private Integer fiscalYearStartMonth = 1;

    @Column(name = "support_email", length = 180)
    private String supportEmail;

    @Column(name = "admin_notification_email", length = 180)
    private String adminNotificationEmail;

    @Column(name = "website_url", length = 255)
    private String websiteUrl;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "updated_by")
    private User updatedBy;
}