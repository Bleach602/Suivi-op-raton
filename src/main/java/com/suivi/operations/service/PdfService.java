package com.suivi.operations.service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.MultiFormatWriter;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.lowagie.text.Chunk;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.Image;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.suivi.operations.dto.OperationDetailDTO;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.format.DateTimeFormatter;
import java.util.Map;

@Service
public class PdfService {

    private static final Color NAVY = new Color(16, 41, 79);
    private static final Color GOLD = new Color(181, 138, 50);
    private static final Color MUTED = new Color(105, 115, 126);
    private static final Color PALE = new Color(244, 247, 250);
    private static final Color DEMO_RED = new Color(160, 35, 35);

    private static final DateTimeFormatter RECEIPT_DATE =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter SWIFT_DATE =
            DateTimeFormatter.ofPattern("dd MMMM yyyy '—' HH:mm");

    private final TechnicalSimulationService technicalSimulationService;

    public PdfService(TechnicalSimulationService technicalSimulationService) {
        this.technicalSimulationService = technicalSimulationService;
    }

    public byte[] generateReceiptSpecimen(OperationDetailDTO operation) {
        return createPdf(document -> {
            addEnvironmentBanner(document);
            addReceiptHeader(document);
            addRule(document);

            addSectionTitle(document, "TRANSFER DETAILS");
            addRule(document);
            addReceiptRow(document, "Unique Reference :", operation.codeSuivi(), true);
            addReceiptRow(document, "Date & Time :", RECEIPT_DATE.format(operation.dateCreation()), false);
            addReceiptRow(document, "Operation Type :", "International Wire Transfer (simulation)", false);
            addReceiptRow(document, "Ordering Customer :", safe(operation.expediteurNom()), false);
            addReceiptRow(document, "Beneficiary :", safe(operation.destinataireNom()), false);
            addReceiptRow(document, "Receiving IBAN :", mask(operation.ibanBeneficiaire(), 4), true);
            addReceiptRow(document, "BIC / SWIFT :", safe(operation.bicBeneficiaire()), false);
            addReceiptRow(document, "Motif :", safe(operation.description()), false);
            addReceiptRow(document, "Status :", receiptStatus(operation), true);

            document.add(Chunk.NEWLINE);
            addAmountRow(document, "AMOUNT RECORDED :", operation);
            addAmountRow(document, "BENEFICIARY AMOUNT (SIMULATED) :", operation);

            document.add(new Paragraph(" ", bodyFont()));
            PdfPTable footer = new PdfPTable(new float[]{75, 25});
            footer.setWidthPercentage(100);
            footer.setSpacingBefore(245);
            footer.getDefaultCell().setBorder(Rectangle.NO_BORDER);

            PdfPCell noteCell = new PdfPCell();
            noteCell.setBorder(Rectangle.NO_BORDER);
            noteCell.setVerticalAlignment(Element.ALIGN_BOTTOM);
            Paragraph note = new Paragraph(
                    "PITB application record generated for demonstration purposes.\n"
                            + "This document is not proof of payment, funds transfer or settlement.\n"
                            + "No bank or SWIFT network has confirmed this operation.",
                    footerFont());
            note.setLeading(14);
            noteCell.addElement(note);
            footer.addCell(noteCell);

            PdfPCell qrCell = new PdfPCell();
            qrCell.setBorder(Rectangle.NO_BORDER);
            qrCell.setHorizontalAlignment(Element.ALIGN_RIGHT);
            qrCell.setVerticalAlignment(Element.ALIGN_BOTTOM);
            qrCell.addElement(createReferenceQr(operation.codeSuivi()));
            Paragraph qrCaption = new Paragraph("DEMO REFERENCE", tinyFont());
            qrCaption.setAlignment(Element.ALIGN_CENTER);
            qrCell.addElement(qrCaption);
            footer.addCell(qrCell);
            document.add(footer);
        });
    }

    public byte[] generateSwiftSpecimen(OperationDetailDTO operation) {
        TechnicalSimulationService.TechnicalSimulationMetadata metadata =
                technicalSimulationService.generate();

        return createPdf(document -> {
            addEnvironmentBanner(document);
            addBrandHeading(document, "SWIFT MT103-STYLE LAYOUT — DEMONSTRATION");
            addWarning(document,
                    "NON-OFFICIAL SPECIMEN — NOT A SWIFT FIN MESSAGE, BANK CONFIRMATION "
                            + "OR PROOF OF TRANSFER. No message is transmitted to a banking network.");

            Font mono = FontFactory.getFont(FontFactory.COURIER, 8.5f, Font.NORMAL, Color.DARK_GRAY);
            addMonoSection(document, "INSTANCE TYPE AND TRANSMISSION");
            addMonoLine(document, mono, "Document status                  : APPLICATION SPECIMEN ONLY");
            addMonoLine(document, mono, "Network delivery                 : " + metadata.networkStatus());
            addMonoLine(document, mono, "Message Input Reference          : " + metadata.messageReference());

            addMonoSection(document, "MESSAGE HEADER — ILLUSTRATIVE");
            addMonoLine(document, mono, "Format reference                 : MT103-style visual layout only");
            addMonoLine(document, mono, "Sender / Receiver                : NOT VERIFIED OR ASSIGNED");

            addMonoSection(document, "MESSAGE TEXT — APPLICATION DATA");
            addMonoLine(document, mono, "20: Sender's Reference");
            addMonoLine(document, mono, operation.codeSuivi());
            addMonoLine(document, mono, "23B: Bank Operation Code");
            addMonoLine(document, mono, "NOT ASSIGNED — EXAMPLE LAYOUT");
            addMonoLine(document, mono, "32A: Value Date / Currency / Amount");
            addMonoLine(document, mono,
                    SWIFT_DATE.format(operation.dateCreation()) + " | "
                            + operation.devise() + " | " + operation.montant().toPlainString());
            addMonoLine(document, mono, "50K: Ordering Customer");
            addMonoLine(document, mono, safe(operation.expediteurNom()));
            addMonoLine(document, mono, "57A: Account with Institution");
            addMonoLine(document, mono,
                    safe(operation.banqueBeneficiaire()) + " | BIC: " + safe(operation.bicBeneficiaire()));
            addMonoLine(document, mono, "59: Beneficiary Customer");
            addMonoLine(document, mono,
                    safe(operation.destinataireNom()) + " | ACCOUNT: "
                            + mask(operation.numeroCompteBeneficiaire(), 4));
            addMonoLine(document, mono, "70: Remittance Information");
            addMonoLine(document, mono, safe(operation.description()));
            addMonoLine(document, mono, "71A: Details of Charges");
            addMonoLine(document, mono, "NOT PROVIDED");

            addMonoSection(document, "MESSAGE TRAILER — SIMULATED METADATA");
            addMonoLine(document, mono, "Network ACK (simulation)          : " + metadata.networkStatus());
            addMonoLine(document, mono, "MIR (internal demo identifier)    : " + metadata.messageReference());
            addMonoLine(document, mono, "CHK (random demo token)           : " + metadata.checkToken());
            addMonoLine(document, mono, "PKI / MAC                         : " + metadata.signatureStatus());
            addMonoLine(document, mono, "Technical note                    : No SWIFT network or bank cryptography used.");

            document.add(Chunk.NEWLINE);
            addWarning(document,
                    "SIMULATED TECHNICAL VALUES — These identifiers are generated by the PITB "
                            + "demonstration backend only. They are not SWIFT acknowledgements, MIRs, "
                            + "checksums, MACs, PKI signatures or evidence of transmission.");
        });
    }

    private void addReceiptHeader(Document document) throws DocumentException {
        PdfPTable header = new PdfPTable(new float[]{55, 45});
        header.setWidthPercentage(100);
        header.setSpacingBefore(8);
        header.setSpacingAfter(18);

        PdfPCell brandCell = new PdfPCell();
        brandCell.setBorder(Rectangle.NO_BORDER);
        Paragraph brand = new Paragraph("PITB", titleFont());
        brand.setSpacingAfter(2);
        brandCell.addElement(brand);
        brandCell.addElement(new Paragraph("PRESTIGE INTERNATIONAL TRUST BANK", tinyFont()));
        header.addCell(brandCell);

        PdfPCell titleCell = new PdfPCell();
        titleCell.setBorder(Rectangle.NO_BORDER);
        titleCell.setHorizontalAlignment(Element.ALIGN_RIGHT);
        Paragraph title = new Paragraph("TRANSACTION RECEIPT", receiptTitleFont());
        title.setAlignment(Element.ALIGN_RIGHT);
        titleCell.addElement(title);
        Paragraph subtitle = new Paragraph("DEMONSTRATION COPY", tinyFont());
        subtitle.setAlignment(Element.ALIGN_RIGHT);
        titleCell.addElement(subtitle);
        header.addCell(titleCell);
        document.add(header);

        Paragraph bankName = new Paragraph("PRESTIGE INTERNATIONAL TRUST BANK", bankNameFont());
        bankName.setSpacingAfter(8);
        document.add(bankName);
    }

    private void addEnvironmentBanner(Document document) throws DocumentException {
        PdfPTable banner = new PdfPTable(1);
        banner.setWidthPercentage(100);
        PdfPCell cell = new PdfPCell(new Phrase(
                "DEMONSTRATION ENVIRONMENT — SIMULATED DATA — NOT A BANKING CONFIRMATION",
                environmentFont()));
        cell.setBackgroundColor(new Color(255, 242, 242));
        cell.setBorderColor(DEMO_RED);
        cell.setPadding(9);
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        banner.addCell(cell);
        banner.setSpacingAfter(8);
        document.add(banner);
    }

    private void addRule(Document document) throws DocumentException {
        PdfPTable rule = new PdfPTable(1);
        rule.setWidthPercentage(100);
        PdfPCell cell = new PdfPCell(new Phrase(" "));
        cell.setFixedHeight(1.2f);
        cell.setBorder(Rectangle.NO_BORDER);
        cell.setBackgroundColor(new Color(220, 226, 232));
        rule.addCell(cell);
        rule.setSpacingAfter(10);
        document.add(rule);
    }

    private void addSectionTitle(Document document, String title) throws DocumentException {
        Paragraph paragraph = new Paragraph(title, sectionFont());
        paragraph.setSpacingBefore(5);
        paragraph.setSpacingAfter(8);
        document.add(paragraph);
    }

    private void addReceiptRow(Document document, String label, String value, boolean bold)
            throws DocumentException {
        PdfPTable row = new PdfPTable(new float[]{27, 73});
        row.setWidthPercentage(100);
        row.setSpacingAfter(7);
        PdfPCell labelCell = new PdfPCell(new Phrase(label, bodyFont()));
        labelCell.setBorder(Rectangle.NO_BORDER);
        labelCell.setPadding(1);
        PdfPCell valueCell = new PdfPCell(new Phrase(value, bold ? boldBodyFont() : bodyFont()));
        valueCell.setBorder(Rectangle.NO_BORDER);
        valueCell.setPadding(1);
        row.addCell(labelCell);
        row.addCell(valueCell);
        document.add(row);
    }

    private void addAmountRow(Document document, String label, OperationDetailDTO operation)
            throws DocumentException {
        PdfPTable row = new PdfPTable(new float[]{55, 45});
        row.setWidthPercentage(100);
        row.setSpacingBefore(5);
        PdfPCell labelCell = new PdfPCell(new Phrase(label, boldBodyFont()));
        labelCell.setBorder(Rectangle.NO_BORDER);
        labelCell.setPadding(2);
        PdfPCell valueCell = new PdfPCell(new Phrase(formatAmount(operation), boldBodyFont()));
        valueCell.setBorder(Rectangle.NO_BORDER);
        valueCell.setHorizontalAlignment(Element.ALIGN_RIGHT);
        valueCell.setPadding(2);
        row.addCell(labelCell);
        row.addCell(valueCell);
        document.add(row);
    }

    private Image createReferenceQr(String reference) throws Exception {
        BitMatrix matrix = new MultiFormatWriter().encode(
                "PITB DEMONSTRATION TRACKING REFERENCE: " + reference,
                BarcodeFormat.QR_CODE, 92, 92,
                Map.of(EncodeHintType.MARGIN, 1));
        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            MatrixToImageWriter.writeToStream(matrix, "PNG", output);
            Image image = Image.getInstance(output.toByteArray());
            image.scaleToFit(66, 66);
            image.setAlignment(Element.ALIGN_RIGHT);
            return image;
        }
    }

    private byte[] createPdf(PdfContent content) {
        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4, 42, 42, 34, 38);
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
        PdfPTable warning = new PdfPTable(1);
        warning.setWidthPercentage(100);
        PdfPCell cell = new PdfPCell(new Phrase(message, warningFont()));
        cell.setBackgroundColor(new Color(248, 244, 232));
        cell.setBorderColor(GOLD);
        cell.setPadding(9);
        warning.addCell(cell);
        warning.setSpacingBefore(8);
        warning.setSpacingAfter(12);
        document.add(warning);
    }

    private void addMonoSection(Document document, String title) throws DocumentException {
        Paragraph paragraph = new Paragraph(
                "------------------------------ " + title + " ------------------------------",
                sectionFont());
        paragraph.setSpacingBefore(9);
        paragraph.setSpacingAfter(5);
        document.add(paragraph);
    }

    private void addMonoLine(Document document, Font font, String value) throws DocumentException {
        Paragraph paragraph = new Paragraph(value, font);
        paragraph.setSpacingAfter(3);
        document.add(paragraph);
    }

    private String receiptStatus(OperationDetailDTO operation) {
        return switch (operation.statut()) {
            case CREEE -> "Pending Review";
            case EN_COURS -> "In Progress";
            case EN_LIVRAISON -> "In Delivery";
            case BLOQUEE -> "Blocked";
            case TERMINEE -> "Completed (application status)";
        };
    }

    private String formatAmount(OperationDetailDTO operation) {
        return String.format("%,.2f %s", operation.montant(), operation.devise())
                .replace(',', ' ').replace('.', ',');
    }

    private String safe(String value) {
        return value == null || value.isBlank() ? "NOT PROVIDED" : value;
    }

    private String mask(String value, int visible) {
        if (value == null || value.isBlank()) {
            return "NOT PROVIDED";
        }
        String normalized = value.trim();
        return normalized.length() <= visible
                ? "••••"
                : "••••••" + normalized.substring(normalized.length() - visible);
    }

    private Font titleFont() {
        return FontFactory.getFont(FontFactory.HELVETICA, 17, Font.BOLD, NAVY);
    }

    private Font receiptTitleFont() {
        return FontFactory.getFont(FontFactory.HELVETICA, 12, Font.BOLD, new Color(35, 40, 45));
    }

    private Font bankNameFont() {
        return FontFactory.getFont(FontFactory.HELVETICA, 13, Font.BOLD, new Color(20, 105, 220));
    }

    private Font sectionFont() {
        return FontFactory.getFont(FontFactory.HELVETICA, 9.5f, Font.BOLD, MUTED);
    }

    private Font bodyFont() {
        return FontFactory.getFont(FontFactory.HELVETICA, 9, Font.NORMAL, new Color(35, 40, 45));
    }

    private Font boldBodyFont() {
        return FontFactory.getFont(FontFactory.HELVETICA, 9, Font.BOLD, new Color(35, 40, 45));
    }

    private Font smallFont() {
        return FontFactory.getFont(FontFactory.HELVETICA, 8, Font.NORMAL, MUTED);
    }

    private Font tinyFont() {
        return FontFactory.getFont(FontFactory.HELVETICA, 6.8f, Font.NORMAL, MUTED);
    }

    private Font footerFont() {
        return FontFactory.getFont(FontFactory.HELVETICA, 7.5f, Font.ITALIC, MUTED);
    }

    private Font warningFont() {
        return FontFactory.getFont(FontFactory.HELVETICA, 8, Font.BOLD, DEMO_RED);
    }

    private Font environmentFont() {
        return FontFactory.getFont(FontFactory.HELVETICA, 8, Font.BOLD, DEMO_RED);
    }

    @FunctionalInterface
    private interface PdfContent {
        void write(Document document) throws DocumentException;
    }
}
