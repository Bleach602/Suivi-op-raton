package com.suivi.operations.service;

import com.lowagie.text.Chunk;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.suivi.operations.dto.OperationDetailDTO;
import org.springframework.stereotype.Service;
import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.format.DateTimeFormatter;

@Service
public class PdfService {
    private static final Color NAVY = new Color(16, 41, 79);
    private static final Color GOLD = new Color(181, 138, 50);
    private static final Color PALE_GOLD = new Color(248, 244, 232);
    private static final Color MUTED = new Color(100, 112, 128);
    private static final DateTimeFormatter DISPLAY_DATE = DateTimeFormatter.ofPattern("dd MMMM yyyy '—' HH:mm");

    public byte[] generateReceiptSpecimen(OperationDetailDTO operation) {
        return createPdf(document -> {
            addBrandHeading(document, "OPERATION RECEIPT — DEMONSTRATION");
            addWarning(document, "DEMO SPECIMEN — NOT A PROOF OF PAYMENT. NOT ISSUED BY A BANK. This illustrative document does not confirm that funds were sent, received or settled.");
            addSectionTitle(document, "OPERATION SUMMARY");
            PdfPTable summary = table(2);
            addRow(summary, "Tracking reference", operation.codeSuivi());
            addRow(summary, "Recorded date", DISPLAY_DATE.format(operation.dateCreation()));
            addRow(summary, "Operation status", operation.statut().name());
            addRow(summary, "Amount recorded", operation.devise() + " " + operation.montant().toPlainString());
            document.add(summary);
            addSectionTitle(document, "PARTIES — LIMITED INFORMATION");
            PdfPTable parties = table(2);
            addRow(parties, "Ordering customer", safe(operation.expediteurNom()));
            addRow(parties, "Beneficiary", safe(operation.destinataireNom()));
            addRow(parties, "Beneficiary bank", safe(operation.banqueBeneficiaire()));
            addRow(parties, "IBAN", mask(operation.ibanBeneficiaire(), 4));
            addRow(parties, "Account number", mask(operation.numeroCompteBeneficiaire(), 4));
            addRow(parties, "BIC", safe(operation.bicBeneficiaire()));
            document.add(parties);
            addSectionTitle(document, "REMITTANCE INFORMATION");
            document.add(new Paragraph(safe(operation.description()), bodyFont()));
            document.add(Chunk.NEWLINE);
            addWarning(document, "APPLICATION RECORD ONLY — The information above reflects data entered in the PITB demonstration application. It is not evidence of a financial transaction or bank settlement.");
        });
    }

    public byte[] generateSwiftSpecimen(OperationDetailDTO operation) {
        return createPdf(document -> {
            addBrandHeading(document, "SWIFT MT103-STYLE LAYOUT — DEMONSTRATION");
            addWarning(document, "NON-OFFICIAL SPECIMEN — NOT A SWIFT FIN MESSAGE, NETWORK ACK, BANK CONFIRMATION OR PROOF OF TRANSFER. This document is not transmitted to any banking network.");
            Font mono = FontFactory.getFont(FontFactory.COURIER, 8.5f, Font.NORMAL, Color.DARK_GRAY);
            addMonoSection(document, "INSTANCE TYPE AND TRANSMISSION");
            addMonoLine(document, mono, "Document status                   : APPLICATION SPECIMEN ONLY");
            addMonoLine(document, mono, "Network delivery                  : NONE — NOT TRANSMITTED");
            addMonoLine(document, mono, "Message Input Reference          : NOT ISSUED");
            addMonoSection(document, "MESSAGE HEADER — ILLUSTRATIVE");
            addMonoLine(document, mono, "Format reference                  : MT103-style visual layout only");
            addMonoLine(document, mono, "Sender / Receiver                 : NOT VERIFIED OR ASSIGNED");
            addMonoSection(document, "MESSAGE TEXT — APPLICATION DATA");
            addMonoLine(document, mono, "20: Sender's Reference");
            addMonoLine(document, mono, operation.codeSuivi());
            addMonoLine(document, mono, "23B: Bank Operation Code");
            addMonoLine(document, mono, "NOT ASSIGNED — EXAMPLE LAYOUT");
            addMonoLine(document, mono, "32A: Value Date / Currency / Amount");
            addMonoLine(document, mono, DISPLAY_DATE.format(operation.dateCreation()) + " | " + operation.devise() + " | " + operation.montant().toPlainString());
            addMonoLine(document, mono, "50K: Ordering Customer");
            addMonoLine(document, mono, safe(operation.expediteurNom()));
            addMonoLine(document, mono, "57A: Account with Institution");
            addMonoLine(document, mono, safe(operation.banqueBeneficiaire()) + " | BIC: " + safe(operation.bicBeneficiaire()));
            addMonoLine(document, mono, "59: Beneficiary Customer");
            addMonoLine(document, mono, safe(operation.destinataireNom()) + " | ACCOUNT: " + mask(operation.numeroCompteBeneficiaire(), 4));
            addMonoLine(document, mono, "70: Remittance Information");
            addMonoLine(document, mono, safe(operation.description()));
            addMonoLine(document, mono, "71A: Details of Charges");
            addMonoLine(document, mono, "NOT PROVIDED");
            addMonoSection(document, "MESSAGE TRAILER");
            addMonoLine(document, mono, "No SWIFT checksum, MAC or PKI signature generated.");
            addMonoLine(document, mono, "No network acknowledgement or delivery confirmation exists.");
            document.add(Chunk.NEWLINE);
            addWarning(document, "VISUAL SPECIMEN ONLY — Field labels are shown for layout illustration. This is not an authentic MT103 message and must not be used as one.");
        });
    }

    private byte[] createPdf(PdfContent content) {
        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4, 46, 46, 42, 42);
            PdfWriter.getInstance(document, output);
            document.open();
            content.write(document);
            document.close();
            return output.toByteArray();
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to generate the demonstration PDF.", exception);
        }
    }
    private void addBrandHeading(Document document, String title) throws DocumentException {
        Paragraph brand = new Paragraph("PRESTIGE INTERNATIONAL TRUST BANK", titleFont());
        brand.setAlignment(Element.ALIGN_CENTER); document.add(brand);
        Paragraph slogan = new Paragraph("TRUST BEYOND BORDERS.", smallFont());
        slogan.setAlignment(Element.ALIGN_CENTER); document.add(slogan);
        Paragraph heading = new Paragraph(title, sectionFont());
        heading.setAlignment(Element.ALIGN_CENTER); heading.setSpacingBefore(18); heading.setSpacingAfter(10); document.add(heading);
    }
    private void addWarning(Document document, String message) throws DocumentException {
        PdfPTable warning = table(1);
        PdfPCell cell = new PdfPCell(new Phrase(message, warningFont()));
        cell.setBackgroundColor(PALE_GOLD); cell.setBorderColor(GOLD); cell.setPadding(10);
        warning.addCell(cell); warning.setSpacingBefore(8); warning.setSpacingAfter(14); document.add(warning);
    }
    private void addSectionTitle(Document document, String title) throws DocumentException {
        Paragraph paragraph = new Paragraph(title, sectionFont());
        paragraph.setSpacingBefore(12); paragraph.setSpacingAfter(7); document.add(paragraph);
    }
    private PdfPTable table(int columns) throws DocumentException {
        PdfPTable table = new PdfPTable(columns); table.setWidthPercentage(100);
        if (columns == 2) table.setWidths(new float[]{34, 66});
        table.setSpacingAfter(8); return table;
    }
    private void addRow(PdfPTable table, String label, String value) {
        PdfPCell left = new PdfPCell(new Phrase(label, smallFont()));
        left.setBackgroundColor(new Color(242,245,248)); left.setBorderColor(new Color(225,230,236)); left.setPadding(7);
        PdfPCell right = new PdfPCell(new Phrase(value, bodyFont()));
        right.setBorderColor(new Color(225,230,236)); right.setPadding(7);
        table.addCell(left); table.addCell(right);
    }
    private void addMonoSection(Document document, String title) throws DocumentException {
        Paragraph p = new Paragraph("------------------------------ " + title + " ------------------------------", sectionFont());
        p.setSpacingBefore(9); p.setSpacingAfter(5); document.add(p);
    }
    private void addMonoLine(Document document, Font font, String value) throws DocumentException {
        Paragraph p = new Paragraph(value, font); p.setSpacingAfter(3); document.add(p);
    }
    private String safe(String value) { return value == null || value.isBlank() ? "NOT PROVIDED" : value; }
    private String mask(String value, int visible) {
        if (value == null || value.isBlank()) return "NOT PROVIDED";
        String normalized = value.trim();
        return normalized.length() <= visible ? "••••" : "••••••" + normalized.substring(normalized.length() - visible);
    }
    private Font titleFont() { return FontFactory.getFont(FontFactory.HELVETICA, 15, Font.BOLD, NAVY); }
    private Font sectionFont() { return FontFactory.getFont(FontFactory.HELVETICA, 9.5f, Font.BOLD, NAVY); }
    private Font bodyFont() { return FontFactory.getFont(FontFactory.HELVETICA, 9, Font.NORMAL, Color.DARK_GRAY); }
    private Font smallFont() { return FontFactory.getFont(FontFactory.HELVETICA, 8, Font.NORMAL, MUTED); }
    private Font warningFont() { return FontFactory.getFont(FontFactory.HELVETICA, 8.5f, Font.BOLD, new Color(112,79,24)); }
    @FunctionalInterface private interface PdfContent { void write(Document document) throws DocumentException; }
}