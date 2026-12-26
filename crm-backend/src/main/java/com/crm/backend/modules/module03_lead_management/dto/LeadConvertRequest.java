package com.crm.backend.modules.module03_lead_management.dto;

import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class LeadConvertRequest {

    private Long existingCompanyId;

    @Size(max = 150, message = "Company name must not exceed 150 characters")
    private String companyName;

    @Size(max = 100, message = "Industry must not exceed 100 characters")
    private String industry;

    private boolean createDeal = false;

    @Size(max = 150, message = "Deal name must not exceed 150 characters")
    private String dealName;

    @PositiveOrZero(message = "Deal amount must be zero or positive")
    private BigDecimal dealAmount;
}