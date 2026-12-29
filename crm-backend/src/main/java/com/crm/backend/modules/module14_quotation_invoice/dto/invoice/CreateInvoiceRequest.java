package com.crm.backend.modules.module14_quotation_invoice.dto.invoice;

import com.crm.backend.modules.module14_quotation_invoice.dto.quotation.LineItemRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.util.List;

@Getter
@Setter
public class CreateInvoiceRequest {

    @Positive(message = "Quotation ID must be a positive number")
    private Long quotationId;

    @Positive(message = "Company ID must be a positive number")
    private Long companyId;

    @Positive(message = "Contact ID must be a positive number")
    private Long contactId;

    @Positive(message = "Deal ID must be a positive number")
    private Long dealId;

    private LocalDate issueDate;

    private LocalDate dueDate;

    private String notes;

    @Valid
    private List<LineItemRequest> items;
}