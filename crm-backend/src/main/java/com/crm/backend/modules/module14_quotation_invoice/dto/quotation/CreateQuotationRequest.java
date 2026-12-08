package com.crm.backend.modules.module14_quotation_invoice.dto.quotation;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.util.List;

@Getter
@Setter
public class CreateQuotationRequest {

    private Long companyId;

    private Long contactId;

    private Long dealId;

    private LocalDate validUntil;

    private String notes;

    @Valid
    @NotEmpty(message = "At least one line item is required")
    private List<LineItemRequest> items;
}