package com.crm.backend.modules.module06_deal_pipeline.dto;

import com.crm.backend.modules.module06_deal_pipeline.entity.DealStage;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
public class CreateDealRequest {

    @NotBlank(message = "Deal name is required")
    @Size(max = 150, message = "Deal name must not exceed 150 characters")
    private String name;

    private Long companyId;

    private Long contactId;

    private Long leadId;

    private Long assignedToId;

    private DealStage stage = DealStage.NEW;

    @NotNull(message = "Deal amount is required")
    @PositiveOrZero(message = "Deal amount must be zero or positive")
    private BigDecimal amount = BigDecimal.ZERO;

    @Min(value = 0, message = "Probability must be between 0 and 100")
    @Max(value = 100, message = "Probability must be between 0 and 100")
    private Integer probability;

    private LocalDate expectedCloseDate;

    private String notes;
}