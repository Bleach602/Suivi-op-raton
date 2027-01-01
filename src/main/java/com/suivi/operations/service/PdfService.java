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
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;

@Service
public class PdfService {

    private static final String REFERENCE = "TRN-20261231170548-870874";
    private static final Color NAVY = new Color(16, 41, 79);
    private static final Color GOLD = new Color(181, 138, 50);
    private static final Color PALE_GOLD = new Color(248, 244, 232);
    private static final Color MUTED = new Color(100, 112, 128);

    public byte[] generateReceiptSpecimen() {
        return createPdf(document -> {
            addBrandHeading(document, "TRANSFER RECEIPT — DEMONSTRATION");
            addWarning(document,
                    "DEMO SPECIMEN — NOT A PROOF OF PAYMENT. NOT ISSUED BY A BANK. "
                            + "This illustrative document does not confirm that funds were sent, received or settled.");

            addSectionTitle(document, "TRANSFER SUMMARY");
            PdfPTable summary = table(2);
            addRow(summary, "Reference", REFERENCE);
            addRow(summary, "Illustrative date", "31 December 2026 — 12:05");
            addRow(summary, "Operation type", "International transfer (example)");
            addRow(summary, "Example amount", "USD 37,500,000.00");
            addRow(summary, "Displayed example status", "COMPLETED / APPROVED — UNVERIFIED");
            document.add(summary);

            addSectionTitle(document, "PARTIES — MASKED DEMONSTRATION DATA");
            PdfPTable parties = table(2);
            addRow(parties, "Ordering customer", "R. S. LAUDER (sample name)");
            addRow(parties, "Originating institution", "SAMPLE SENDING BANK");
            addRow(parties, "Origin account", "••••••4501");
            addRow(parties, "Beneficiary", "PALESSONGA MAXIME (sample name)");
            addRow(parties, "Beneficiary institution", "SAMPLE RECEIVING BANK");
            addRow(parties, "IBAN / Account", "CG••••••••••••••••0281");
            addRow(parties, "BIC / SWIFT", "SAMPLEBICXXX");
            document.add(parties);

            addSectionTitle(document, "REMITTANCE INFORMATION");
            document.add(new Paragraph(
                    "QR KEY EN ATTENTE POUR LA CONFIRMATION DE VOTRE VIREMENT",
                    bodyFont()
            ));
            document.add(Chunk.NEWLINE);
            addWarning(document, "PREVIEW ONLY — This PDF is a design specimen and has no financial or legal value.");
        });
    }

    public byte[] generateSwiftSpecimen() {
        return createPdf(document -> {
            addBrandHeading(document, "SWIFT MESSAGE LAYOUT — DEMONSTRATION");
            addWarning(document,
                    "NON-OFFICIAL SPECIMEN — NOT A SWIFT FIN MESSAGE, NETWORK ACK, BANK CONFIRMATION "
                            + "OR PROOF OF TRANSFER. Values below are illustrative and are not authenticated.");

            Font mono = FontFactory.getFont(FontFactory.COURIER, 8.5f, Font.NORMAL, Color.DARK_GRAY);
            addMonoSection(document, "INSTANCE TYPE AND TRANSMISSION");
            addMonoLine(document, mono, "Illustrative transmission status : SAMPLE ONLY — NOT NETWORK ACK");
            addMonoLine(document, mono, "Priority / Delivery              : Normal (example)");
            addMonoLine(document, mono, "Message Input Reference          : [NOT ISSUED]");
            addMonoSection(document, "MESSAGE HEADER");
            addMonoLine(document, mono, "Message format                   : Illustrative FIN 103 layout");
            addMonoLine(document, mono, "Sender                           : SAMPLE SENDING INSTITUTION");
            addMonoLine(document, mono, "Receiver                         : SAMPLE RECEIVING INSTITUTION");
            addMonoSection(document, "MESSAGE TEXT");
            addMonoLine(document, mono, "20: Sender's Reference");
            addMonoLine(document, mono, REFERENCE);
            addMonoLine(document, mono, "23B: Bank Operation Code");
            addMonoLine(document, mono, "CRED (example field value)");
            addMonoLine(document, mono, "32A: Value Date / Currency / Amount");
            addMonoLine(document, mono, "Date: 31 Dec 2026 | Currency: USD | Amount: 37,500,000.00 (EXAMPLE)");
            addMonoLine(document, mono, "50K: Ordering Customer");
            addMonoLine(document, mono, "R. S. LAUDER | ACCOUNT ••••••4501 | ADDRESS OMITTED");
            addMonoLine(document, mono, "57A: Account with Institution");
            addMonoLine(document, mono, "SAMPLE RECEIVING BANK | BIC: SAMPLEBICXXX");
            addMonoLine(document, mono, "59: Beneficiary Customer");
            addMonoLine(document, mono, "PALESSONGA MAXIME | ACCOUNT DETAILS MASKED");
            addMonoLine(document, mono, "70: Remittance Information");
            addMonoLine(document, mono, "QR KEY EN ATTENTE POUR LA CONFIRMATION DE VOTRE VIREMENT");
            addMonoLine(document, mono, "71A: Details of Charges");
            addMonoLine(document, mono, "OUR (example)");
            addMonoSection(document, "MESSAGE TRAILER");
            addMonoLine(document, mono, "[NO SWIFT CHECKSUM, MAC OR PKI SIGNATURE — NOT GENERATED]");
            addMonoSection(document, "INTERVENTION — DEMONSTRATION ONLY");
            addMonoLine(document, mono, "Category       : SAMPLE REPORT");
            addMonoLine(document, mono, "Application    : DESIGN PREVIEW");
            addMonoLine(document, mono, "Operator       : NOT APPLICABLE");
            addMonoLine(document, mono, "Network result : NONE — NO NETWORK TRANSMISSION");
            document.add(Chunk.NEWLINE);
            addWarning(document, "This document is a visual mockup only. It cannot be used to verify or claim a bank transfer.");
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
        brand.setAlignment(Element.ALIGN_CENTER);
        document.add(brand);
        Paragraph slogan = new Paragraph("TRUST BEYOND BORDERS.", smallFont());
        slogan.setAlignment(Element.ALIGN_CENTER);
        document.add(slogan);
        Paragraph heading = new Paragraph(title, sectionFont());
        heading.setAlignment(Element.ALIGN_CENTER);
        heading.setSpacingBefore(18);
        heading.setSpacingAfter(10);
        document.add(heading);
    }

    private void addWarning(Document document, String message) throws DocumentException {
        PdfPTable warning = table(1);
        PdfPCell cell = new PdfPCell(new Phrase(message, warningFont()));
        cell.setBackgroundColor(PALE_GOLD);
        cell.setBorderColor(GOLD);
        cell.setPadding(10);
        warning.addCell(cell);
        warning.setSpacingBefore(8);
        warning.setSpacingAfter(14);
        document.add(warning);
    }

    private void addSectionTitle(Document document, String title) throws DocumentException {
        Paragraph paragraph = new Paragraph(title, sectionFont());
        paragraph.setSpacingBefore(12);
        paragraph.setSpacingAfter(7);
        document.add(paragraph);
    }

    private PdfPTable table(int columns) throws DocumentException {
        PdfPTable table = new PdfPTable(columns);
        table.setWidthPercentage(100);
        if (columns == 2) {
            table.setWidths(new float[]{34, 66});
        }
        table.setSpacingAfter(8);
        return table;
    }

    private void addRow(PdfPTable table, String label, String value) {
        PdfPCell left = new PdfPCell(new Phrase(label, smallFont()));
        left.setBackgroundColor(new Color(242, 245, 248));
        left.setBorderColor(new Color(225, 230, 236));
        left.setPadding(7);
        PdfPCell right = new PdfPCell(new Phrase(value, bodyFont()));
        right.setBorderColor(new Color(225, 230, 236));
        right.setPadding(7);
        table.addCell(left);
        table.addCell(right);
    }

    private void addMonoSection(Document document, String title) throws DocumentException {
        Paragraph paragraph = new Paragraph(
                "------------------------------ " + title + " ------------------------------",
                sectionFont()
        );
        paragraph.setSpacingBefore(9);
        paragraph.setSpacingAfter(5);
        document.add(paragraph);
    }

    private void addMonoLine(Document document, Font font, String value) throws DocumentException {
        Paragraph paragraph = new Paragraph(value, font);
        paragraph.setSpacingAfter(3);
        document.add(paragraph);
    }

    private Font titleFont() {
        return FontFactory.getFont(FontFactory.HELVETICA, 15, Font.BOLD, NAVY);
    }

    private Font sectionFont() {
        return FontFactory.getFont(FontFactory.HELVETICA, 9.5f, Font.BOLD, NAVY);
    }

    private Font bodyFont() {
        return FontFactory.getFont(FontFactory.HELVETICA, 9, Font.NORMAL, Color.DARK_GRAY);
    }

    private Font smallFont() {
        return FontFactory.getFont(FontFactory.HELVETICA, 8, Font.NORMAL, MUTED);
    }

    private Font warningFont() {
        return FontFactory.getFont(FontFactory.HELVETICA, 8.5f, Font.BOLD, new Color(112, 79, 24));
    }

    @FunctionalInterface
    private interface PdfContent {
        void write(Document document) throws DocumentException;
    }
}
