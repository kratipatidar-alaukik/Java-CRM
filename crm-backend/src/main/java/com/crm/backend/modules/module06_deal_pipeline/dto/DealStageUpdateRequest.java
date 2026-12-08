package com.crm.backend.modules.module06_deal_pipeline.dto;

import com.crm.backend.modules.module06_deal_pipeline.entity.DealStage;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class DealStageUpdateRequest {

    @NotNull(message = "Target stage is required")
    private DealStage stage;

    @Size(max = 500, message = "Lost reason must not exceed 500 characters")
    private String lostReason;

    @Size(max = 500, message = "Notes must not exceed 500 characters")
    private String notes;
}