package com.crm.backend.modules.module14_quotation_invoice.mapper;

import com.crm.backend.modules.module14_quotation_invoice.dto.quotation.LineItemResponse;
import com.crm.backend.modules.module14_quotation_invoice.dto.quotation.QuotationResponse;
import com.crm.backend.modules.module14_quotation_invoice.entity.Quotation;
import com.crm.backend.modules.module14_quotation_invoice.entity.QuotationItem;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class QuotationMapper {

    public QuotationResponse toResponse(Quotation quotation, boolean includeItems) {
        if (quotation == null) {
            return null;
        }

        List<LineItemResponse> items = includeItems && quotation.getItems() != null
                ? quotation.getItems().stream().map(this::toItemResponse).toList()
                : List.of();

        return QuotationResponse.builder()
                .id(quotation.getId())
                .quotationNumber(quotation.getQuotationNumber())
                .companyId(quotation.getCompany() != null ? quotation.getCompany().getId() : null)
                .companyName(quotation.getCompany() != null ? quotation.getCompany().getName() : null)
                .contactId(quotation.getContactId())
                .dealId(quotation.getDeal() != null ? quotation.getDeal().getId() : null)
                .dealName(quotation.getDeal() != null ? quotation.getDeal().getName() : null)
                .createdById(quotation.getCreatedBy() != null ? quotation.getCreatedBy().getId() : null)
                .createdByName(quotation.getCreatedBy() != null ? quotation.getCreatedBy().getFullName() : null)
                .status(quotation.getStatus())
                .subtotal(quotation.getSubtotal())
                .discountAmount(quotation.getDiscountAmount())
                .taxAmount(quotation.getTaxAmount())
                .totalAmount(quotation.getTotalAmount())
                .validUntil(quotation.getValidUntil())
                .notes(quotation.getNotes())
                .items(items)
                .createdAt(quotation.getCreatedAt())
                .updatedAt(quotation.getUpdatedAt())
                .build();
    }

    public LineItemResponse toItemResponse(QuotationItem item) {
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