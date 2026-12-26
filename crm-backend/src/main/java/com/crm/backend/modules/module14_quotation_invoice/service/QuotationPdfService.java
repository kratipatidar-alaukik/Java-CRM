package com.crm.backend.modules.module14_quotation_invoice.service;

import com.crm.backend.common.exception.CrmException;
import com.crm.backend.modules.module14_quotation_invoice.dto.quotation.LineItemResponse;
import com.crm.backend.modules.module14_quotation_invoice.dto.quotation.QuotationResponse;
import com.crm.backend.modules.module14_quotation_invoice.entity.Quotation;
import com.crm.backend.modules.module14_quotation_invoice.mapper.QuotationMapper;
import com.crm.backend.modules.module14_quotation_invoice.repository.QuotationRepository;
import com.crm.backend.modules.module17_settings_audit_security.entity.CompanySettings;
import com.crm.backend.modules.module17_settings_audit_security.repository.CompanySettingsRepository;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * Generates branded A4 PDF documents for commercial quotations (Module 14).
 */
@Service
@RequiredArgsConstructor
public class QuotationPdfService {

    private static final Color BRAND_NAVY = new Color(15, 23, 42);
    private static final Color BRAND_BLUE = new Color(29, 78, 216);
    private static final Color MUTED_TEXT = new Color(100, 116, 139);
    private static final Color BORDER_SLATE = new Color(226, 232, 240);
    private static final Color LIGHT_BG = new Color(248, 250, 252);
    private static final DateTimeFormatter DATE_FMT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd").withZone(ZoneOffset.UTC);

    private final QuotationRepository quotationRepository;
    private final QuotationMapper quotationMapper;
    private final CompanySettingsRepository companySettingsRepository;

    @Transactional(readOnly = true)
    public byte[] generateQuotationPdf(Long quotationId) {
        Quotation entity = quotationRepository.findByIdWithDetails(quotationId)
                .orElseThrow(() -> CrmException.notFound("Quotation not found with id: " + quotationId));
        QuotationResponse q = quotationMapper.toResponse(entity, true);
        CompanySettings settings = companySettingsRepository.findFirstWithDetails().orElse(null);

        String companyTitle = settings != null && settings.getCompanyName() != null
                ? settings.getCompanyName()
                : "CRM Enterprise Inc.";
        String supportEmail = settings != null && settings.getSupportEmail() != null
                ? settings.getSupportEmail()
                : "sales@crm.local";
        String currencyCode = settings != null && settings.getDefaultCurrency() != null
                ? settings.getDefaultCurrency().toUpperCase(Locale.ROOT)
                : "USD";

        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4, 36, 36, 36, 36);
            PdfWriter.getInstance(doc, out);
            doc.open();

            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, Color.WHITE);
            Font subtitleFont = FontFactory.getFont(FontFactory.HELVETICA, 9, new Color(203, 213, 225));
            Font badgeFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 13, Color.WHITE);
            Font sectionFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, BRAND_NAVY);
            Font labelFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, MUTED_TEXT);
            Font bodyFont = FontFactory.getFont(FontFactory.HELVETICA, 9, BRAND_NAVY);
            Font bodyBold = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, BRAND_NAVY);
            Font thFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8.5f, BRAND_NAVY);
            Font totalFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, BRAND_BLUE);

            // Header Banner
            PdfPTable header = new PdfPTable(new float[]{3f, 1.5f});
            header.setWidthPercentage(100);
            header.setSpacingAfter(16);

            PdfPCell brandCell = new PdfPCell();
            brandCell.setBackgroundColor(BRAND_NAVY);
            brandCell.setBorder(Rectangle.NO_BORDER);
            brandCell.setPadding(16);
            brandCell.addElement(new Paragraph(companyTitle, titleFont));
            Paragraph emailP = new Paragraph(supportEmail, subtitleFont);
            emailP.setSpacingBefore(4);
            brandCell.addElement(emailP);
            header.addCell(brandCell);

            PdfPCell docTypeCell = new PdfPCell();
            docTypeCell.setBackgroundColor(BRAND_NAVY);
            docTypeCell.setBorder(Rectangle.NO_BORDER);
            docTypeCell.setPadding(16);
            docTypeCell.setHorizontalAlignment(Element.ALIGN_RIGHT);
            docTypeCell.setVerticalAlignment(Element.ALIGN_MIDDLE);
            Paragraph qLabel = new Paragraph("QUOTATION", badgeFont);
            qLabel.setAlignment(Element.ALIGN_RIGHT);
            Paragraph qNum = new Paragraph(safe(q.getQuotationNumber()), subtitleFont);
            qNum.setAlignment(Element.ALIGN_RIGHT);
            qNum.setSpacingBefore(4);
            docTypeCell.addElement(qLabel);
            docTypeCell.addElement(qNum);
            header.addCell(docTypeCell);
            doc.add(header);

            // Metadata Grid
            PdfPTable meta = new PdfPTable(new float[]{1f, 1f});
            meta.setWidthPercentage(100);
            meta.setSpacingAfter(16);

            PdfPCell customerBox = boxedCell();
            customerBox.addElement(new Paragraph("PREPARED FOR", sectionFont));
            customerBox.addElement(new Paragraph(
                    q.getCompanyName() != null ? q.getCompanyName() : "Customer Account", bodyBold));
            if (q.getDealName() != null) {
                customerBox.addElement(new Paragraph("Deal: " + q.getDealName(), bodyFont));
            }
            if (q.getCreatedByName() != null) {
                customerBox.addElement(new Paragraph("Prepared by: " + q.getCreatedByName(), bodyFont));
            }
            meta.addCell(customerBox);

            PdfPCell infoBox = boxedCell();
            infoBox.addElement(new Paragraph("QUOTATION DETAILS", sectionFont));
            infoBox.addElement(new Paragraph("Status: " + q.getStatus().name(), bodyBold));
            infoBox.addElement(new Paragraph(
                    "Created: " + (q.getCreatedAt() != null ? DATE_FMT.format(q.getCreatedAt()) : "-"), bodyFont));
            infoBox.addElement(new Paragraph(
                    "Valid Until: " + (q.getValidUntil() != null ? q.getValidUntil().toString() : "Upon acceptance"),
                    bodyFont));
            meta.addCell(infoBox);
            doc.add(meta);

            // Line Items Table
            PdfPTable table = new PdfPTable(new float[]{0.5f, 3.2f, 0.7f, 1.3f, 1.1f, 0.8f, 1.4f});
            table.setWidthPercentage(100);
            table.setSpacingAfter(14);

            addTableHeader(table, "#", thFont, Element.ALIGN_CENTER);
            addTableHeader(table, "Item & Description", thFont, Element.ALIGN_LEFT);
            addTableHeader(table, "Qty", thFont, Element.ALIGN_RIGHT);
            addTableHeader(table, "Unit Price", thFont, Element.ALIGN_RIGHT);
            addTableHeader(table, "Discount", thFont, Element.ALIGN_RIGHT);
            addTableHeader(table, "Tax %", thFont, Element.ALIGN_RIGHT);
            addTableHeader(table, "Line Total", thFont, Element.ALIGN_RIGHT);

            List<LineItemResponse> items = q.getItems() != null ? q.getItems() : List.of();
            for (int i = 0; i < items.size(); i++) {
                LineItemResponse item = items.get(i);
                Color rowBg = (i % 2 == 1) ? LIGHT_BG : Color.WHITE;

                addTableCell(table, String.valueOf(i + 1), bodyFont, Element.ALIGN_CENTER, rowBg);
                String desc = item.getDescription() != null && !item.getDescription().isBlank()
                        ? item.getItemName() + "\n" + item.getDescription()
                        : safe(item.getItemName());
                addTableCell(table, desc, bodyFont, Element.ALIGN_LEFT, rowBg);
                addTableCell(table, String.valueOf(item.getQuantity() != null ? item.getQuantity() : 0),
                        bodyFont, Element.ALIGN_RIGHT, rowBg);
                addTableCell(table, formatMoney(item.getUnitPrice(), currencyCode), bodyFont, Element.ALIGN_RIGHT, rowBg);
                addTableCell(table, formatMoney(item.getDiscountAmount(), currencyCode), bodyFont, Element.ALIGN_RIGHT, rowBg);
                addTableCell(table, formatPercent(item.getTaxRate()), bodyFont, Element.ALIGN_RIGHT, rowBg);
                addTableCell(table, formatMoney(item.getLineTotal(), currencyCode), bodyBold, Element.ALIGN_RIGHT, rowBg);
            }
            doc.add(table);

            // Totals Box
            PdfPTable totalsWrapper = new PdfPTable(new float[]{2.2f, 1.8f});
            totalsWrapper.setWidthPercentage(100);
            totalsWrapper.setSpacingAfter(16);

            PdfPCell spacer = new PdfPCell(new Phrase(""));
            spacer.setBorder(Rectangle.NO_BORDER);
            totalsWrapper.addCell(spacer);

            PdfPTable totals = new PdfPTable(new float[]{1f, 1f});
            totals.setWidthPercentage(100);
            addTotalRow(totals, "Subtotal", formatMoney(q.getSubtotal(), currencyCode), labelFont, bodyFont, false);
            addTotalRow(totals, "Discount", "-" + formatMoney(q.getDiscountAmount(), currencyCode), labelFont, bodyFont, false);
            addTotalRow(totals, "Tax", formatMoney(q.getTaxAmount(), currencyCode), labelFont, bodyFont, false);
            addTotalRow(totals, "Total", formatMoney(q.getTotalAmount(), currencyCode), totalFont, totalFont, true);

            PdfPCell totalsCell = new PdfPCell(totals);
            totalsCell.setBorderColor(BORDER_SLATE);
            totalsCell.setPadding(8);
            totalsCell.setBackgroundColor(LIGHT_BG);
            totalsWrapper.addCell(totalsCell);
            doc.add(totalsWrapper);

            // Notes
            if (q.getNotes() != null && !q.getNotes().isBlank()) {
                Paragraph notesTitle = new Paragraph("NOTES & TERMS", sectionFont);
                notesTitle.setSpacingAfter(4);
                doc.add(notesTitle);
                Paragraph notesBody = new Paragraph(q.getNotes(), bodyFont);
                notesBody.setSpacingAfter(14);
                doc.add(notesBody);
            }

            Paragraph footer = new Paragraph(
                    "Generated by " + companyTitle + " CRM · Currency: " + currencyCode,
                    FontFactory.getFont(FontFactory.HELVETICA, 8, MUTED_TEXT)
            );
            footer.setAlignment(Element.ALIGN_CENTER);
            footer.setSpacingBefore(12);
            doc.add(footer);

            doc.close();
            return out.toByteArray();
        } catch (DocumentException ex) {
            throw new IllegalStateException("Failed to generate quotation PDF", ex);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to write quotation PDF stream", ex);
        }
    }

    private PdfPCell boxedCell() {
        PdfPCell cell = new PdfPCell();
        cell.setBorderColor(BORDER_SLATE);
        cell.setBackgroundColor(LIGHT_BG);
        cell.setPadding(10);
        return cell;
    }

    private void addTableHeader(PdfPTable table, String text, Font font, int align) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBackgroundColor(LIGHT_BG);
        cell.setBorderColor(BORDER_SLATE);
        cell.setPadding(7);
        cell.setHorizontalAlignment(align);
        table.addCell(cell);
    }

    private void addTableCell(PdfPTable table, String text, Font font, int align, Color bg) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBackgroundColor(bg);
        cell.setBorderColor(BORDER_SLATE);
        cell.setPadding(6);
        cell.setHorizontalAlignment(align);
        table.addCell(cell);
    }

    private void addTotalRow(
            PdfPTable table,
            String label,
            String value,
            Font labelFont,
            Font valueFont,
            boolean topBorder
    ) {
        PdfPCell left = new PdfPCell(new Phrase(label, labelFont));
        left.setBorder(topBorder ? Rectangle.TOP : Rectangle.NO_BORDER);
        left.setBorderColor(BORDER_SLATE);
        left.setPadding(4);
        table.addCell(left);

        PdfPCell right = new PdfPCell(new Phrase(value, valueFont));
        right.setBorder(topBorder ? Rectangle.TOP : Rectangle.NO_BORDER);
        right.setBorderColor(BORDER_SLATE);
        right.setPadding(4);
        right.setHorizontalAlignment(Element.ALIGN_RIGHT);
        table.addCell(right);
    }

    private String formatMoney(BigDecimal amount, String currencyCode) {
        BigDecimal safeAmount = amount != null ? amount : BigDecimal.ZERO;
        NumberFormat fmt = NumberFormat.getNumberInstance(Locale.US);
        fmt.setMinimumFractionDigits(2);
        fmt.setMaximumFractionDigits(2);
        return currencyCode + " " + fmt.format(safeAmount);
    }

    private String formatPercent(BigDecimal rate) {
        BigDecimal safeRate = rate != null ? rate : BigDecimal.ZERO;
        return safeRate.stripTrailingZeros().toPlainString() + "%";
    }

    private String safe(String text) {
        return text == null ? "" : text;
    }
}
