package com.crm.backend.modules.module14_quotation_invoice.service;

import com.crm.backend.modules.module14_quotation_invoice.dto.quotation.LineItemRequest;
import lombok.Getter;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
public class BillingCalculationService {

    private static final BigDecimal HUNDRED = new BigDecimal("100");

    public LineCalculation calculateLine(LineItemRequest req) {
        BigDecimal qty = BigDecimal.valueOf(req.getQuantity());
        BigDecimal unitPrice = scale(req.getUnitPrice());
        BigDecimal gross = scale(unitPrice.multiply(qty));

        BigDecimal rawDiscount = req.getDiscountAmount() != null ? scale(req.getDiscountAmount()) : BigDecimal.ZERO;
        BigDecimal discount = rawDiscount.min(gross); // Never discount more than line gross

        BigDecimal taxable = gross.subtract(discount);
        BigDecimal taxRate = req.getTaxRate() != null ? req.getTaxRate() : BigDecimal.ZERO;
        BigDecimal tax = scale(taxable.multiply(taxRate).divide(HUNDRED, 4, RoundingMode.HALF_UP));
        BigDecimal lineTotal = scale(taxable.add(tax));

        return new LineCalculation(gross, discount, tax, lineTotal);
    }

    public DocumentTotals calculateTotals(List<LineCalculation> lines) {
        BigDecimal subtotal = BigDecimal.ZERO;
        BigDecimal discount = BigDecimal.ZERO;
        BigDecimal tax = BigDecimal.ZERO;
        BigDecimal total = BigDecimal.ZERO;

        for (LineCalculation line : lines) {
            subtotal = subtotal.add(line.getGross());
            discount = discount.add(line.getDiscount());
            tax = tax.add(line.getTax());
            total = total.add(line.getLineTotal());
        }

        return new DocumentTotals(scale(subtotal), scale(discount), scale(tax), scale(total));
    }

    public BigDecimal scale(BigDecimal value) {
        return value == null ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
                : value.setScale(2, RoundingMode.HALF_UP);
    }

    @Getter
    public static class LineCalculation {
        private final BigDecimal gross;
        private final BigDecimal discount;
        private final BigDecimal tax;
        private final BigDecimal lineTotal;

        public LineCalculation(BigDecimal gross, BigDecimal discount, BigDecimal tax, BigDecimal lineTotal) {
            this.gross = gross;
            this.discount = discount;
            this.tax = tax;
            this.lineTotal = lineTotal;
        }
    }

    @Getter
    public static class DocumentTotals {
        private final BigDecimal subtotal;
        private final BigDecimal discountAmount;
        private final BigDecimal taxAmount;
        private final BigDecimal totalAmount;

        public DocumentTotals(
                BigDecimal subtotal,
                BigDecimal discountAmount,
                BigDecimal taxAmount,
                BigDecimal totalAmount
        ) {
            this.subtotal = subtotal;
            this.discountAmount = discountAmount;
            this.taxAmount = taxAmount;
            this.totalAmount = totalAmount;
        }
    }
}