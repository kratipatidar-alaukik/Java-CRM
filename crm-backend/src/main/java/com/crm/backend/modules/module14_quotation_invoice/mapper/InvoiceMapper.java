package com.crm.backend.modules.module14_quotation_invoice.mapper;

import com.crm.backend.modules.module14_quotation_invoice.dto.invoice.InvoiceResponse;
import com.crm.backend.modules.module14_quotation_invoice.dto.quotation.LineItemResponse;
import com.crm.backend.modules.module14_quotation_invoice.entity.Invoice;
import com.crm.backend.modules.module14_quotation_invoice.entity.InvoiceItem;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class InvoiceMapper {

    public InvoiceResponse toResponse(Invoice invoice, boolean includeItems) {
        if (invoice == null) {
            return null;
        }

        List<LineItemResponse> items = includeItems && invoice.getItems() != null
                ? invoice.getItems().stream().map(this::toItemResponse).toList()
                : List.of();

        return InvoiceResponse.builder()
                .id(invoice.getId())
                .invoiceNumber(invoice.getInvoiceNumber())
                .quotationId(invoice.getQuotation() != null ? invoice.getQuotation().getId() : null)
                .quotationNumber(invoice.getQuotation() != null ? invoice.getQuotation().getQuotationNumber() : null)
                .companyId(invoice.getCompany() != null ? invoice.getCompany().getId() : null)
                .companyName(invoice.getCompany() != null ? invoice.getCompany().getName() : null)
                .contactId(invoice.getContactId())
                .dealId(invoice.getDeal() != null ? invoice.getDeal().getId() : null)
                .dealName(invoice.getDeal() != null ? invoice.getDeal().getName() : null)
                .createdById(invoice.getCreatedBy() != null ? invoice.getCreatedBy().getId() : null)
                .createdByName(invoice.getCreatedBy() != null ? invoice.getCreatedBy().getFullName() : null)
                .status(invoice.getStatus())
                .subtotal(invoice.getSubtotal())
                .discountAmount(invoice.getDiscountAmount())
                .taxAmount(invoice.getTaxAmount())
                .totalAmount(invoice.getTotalAmount())
                .amountPaid(invoice.getAmountPaid())
                .amountDue(invoice.getAmountDue())
                .issueDate(invoice.getIssueDate())
                .dueDate(invoice.getDueDate())
                .paidAt(invoice.getPaidAt())
                .notes(invoice.getNotes())
                .items(items)
                .createdAt(invoice.getCreatedAt())
                .updatedAt(invoice.getUpdatedAt())
                .build();
    }

    public LineItemResponse toItemResponse(InvoiceItem item) {
        return LineItemResponse.builder()
                .id(item.getId())
                .productId(item.getProductId())
                .itemName(item.getItemName())
                .description(item.getDescription())
                .quantity(item.getQuantity())
                .unitPrice(item.getUnitPrice())
                .taxRate(item.getTaxRate())
                .discountAmount(item.getDiscountAmount())
                .lineTotal(item.getLineTotal())
                .build();
    }
}