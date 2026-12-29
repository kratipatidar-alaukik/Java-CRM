package com.crm.backend.modules.module14_quotation_invoice.dto.quotation;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.util.List;

@Getter
@Setter
public class CreateQuotationRequest {

    @Positive(message = "Company ID must be a positive number")
    private Long companyId;

    @Positive(message = "Contact ID must be a positive number")
    private Long contactId;

    @Positive(message = "Deal ID must be a positive number")
    private Long dealId;

    private LocalDate validUntil;

    private String notes;

    @Valid
    @NotEmpty(message = "At least one line item is required")
    private List<LineItemRequest> items;
}