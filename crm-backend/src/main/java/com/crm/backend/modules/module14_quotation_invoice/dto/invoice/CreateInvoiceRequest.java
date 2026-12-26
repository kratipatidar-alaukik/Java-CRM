package com.crm.backend.modules.module14_quotation_invoice.dto.invoice;

import com.crm.backend.modules.module14_quotation_invoice.dto.quotation.LineItemRequest;
import jakarta.validation.Valid;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.util.List;

@Getter
@Setter
public class CreateInvoiceRequest {

    private Long quotationId;

    private Long companyId;

    private Long contactId;

    private Long dealId;

    private LocalDate issueDate;

    private LocalDate dueDate;

    private String notes;

    @Valid
    private List<LineItemRequest> items;
}