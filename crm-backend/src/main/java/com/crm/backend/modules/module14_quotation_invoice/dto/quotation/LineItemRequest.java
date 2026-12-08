package com.crm.backend.modules.module14_quotation_invoice.dto.quotation;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class LineItemRequest {

    private Long productId;

    @NotBlank(message = "Item name is required")
    @Size(max = 150, message = "Item name must not exceed 150 characters")
    private String itemName;

    @Size(max = 500, message = "Description must not exceed 500 characters")
    private String description;

    @NotNull(message = "Quantity is required")
    @Min(value = 1, message = "Quantity must be at least 1")
    private Integer quantity = 1;

    @NotNull(message = "Unit price is required")
    @DecimalMin(value = "0.00", message = "Unit price must be zero or positive")
    private BigDecimal unitPrice;

    @DecimalMin(value = "0.00", message = "Tax rate must be zero or positive")
    private BigDecimal taxRate = BigDecimal.ZERO;

    @DecimalMin(value = "0.00", message = "Discount amount must be zero or positive")
    private BigDecimal discountAmount = BigDecimal.ZERO;
}