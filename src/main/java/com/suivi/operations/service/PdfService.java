package com.suivi.operations.service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.MultiFormatWriter;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.lowagie.text.Chunk;
import com.lowagie.text.Document;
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

    /* Palette stricte : Navy + Or + neutres */
    private static final Color NAVY = new Color(16, 41, 79);
    private static final Color GOLD_INK = new Color(138, 104, 40);
    private static final Color AMBER = new Color(151, 104, 30);
    private static final Color MUTED = new Color(102, 112, 133);
    private static final Color INK = new Color(38, 52, 73);
    private static final Color LINE = new Color(225, 230, 236);
    private static final Color LINE_SOFT = new Color(240, 243, 247);
    private static final Color PALE_GOLD = new Color(250, 246, 236);

    private static final DateTimeFormatter RECEIPT_DATE =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
    private static final DateTimeFormatter SWIFT_TOP_DATE =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter SWIFT_VALUE_DATE =
            DateTimeFormatter.ofPattern("dd MMM, yyyy");

    private static final String EMPTY = "—";

    private final TechnicalSimulationService technicalSimulationService;

    public PdfService(TechnicalSimulationService technicalSimulationService) {
        this.technicalSimulationService = technicalSimulationService;
    }

    /* =========================================================
       REÇU DE TRANSACTION — mise en page institutionnelle
       ========================================================= */
    public byte[] generateReceiptSpecimen(OperationDetailDTO operation) {
        return createPdf(document -> {
            addReceiptHeader(document, operation);
            addRule(document);

            addSectionTitle(document, "DÉTAILS DE LA TRANSACTION");
            addRule(document);

            addReceiptRow(document, "Référence unique", operation.codeSuivi(), true);
            addReceiptRow(document, "Date et heure",
                    RECEIPT_DATE.format(operation.dateCreation()), false);
            addReceiptRow(document, "Type d’opération",
                    "Virement international", false);
            addReceiptRow(document, "Donneur d’ordre",
                    safe(operation.expediteurNom()), false);
            addReceiptRow(document, "Bénéficiaire",
                    safe(operation.destinataireNom()), false);
            addReceiptRow(document, "IBAN bénéficiaire",
                    safe(operation.ibanBeneficiaire()), true);
            addReceiptRow(document, "BIC / SWIFT",
                    safe(operation.bicBeneficiaire()), false);
            addReceiptRow(document, "Motif",
                    safe(operation.description()), false);
            addStatusRow(document, "Statut", receiptStatus(operation));

            document.add(Chunk.NEWLINE);
            addAmountRow(document, "Montant débité",
                    formatAmount(operation), false);
            addAmountRow(document, "Montant crédité",
                    formatAmount(operation), true);

            document.add(Chunk.NEWLINE);
            document.add(Chunk.NEWLINE);
            document.add(Chunk.NEWLINE);

            addReceiptFooter(document, operation);
        });
    }

    /* =========================================================
       SPÉCIMEN SWIFT MT103 — mise en page technique maîtrisée
       ========================================================= */
    public byte[] generateSwiftSpecimen(OperationDetailDTO operation) {
        TechnicalSimulationService.TechnicalSimulationMetadata metadata =
                technicalSimulationService.generate();

        return createPdf(document -> {
            addSwiftTopBar(document, operation);
            document.add(new Paragraph(" ", monoFont()));

            Font mono = monoFont();
            Font monoBold = monoBoldFont();
            Font monoAccent = monoAccentFont();

            addMonoSectionLine(document, "TYPE D’INSTANCE ET TRANSMISSION");
            addMonoLine(document, mono,
                    "Notification d’origine transmise (spécimen applicatif)");
            addMonoLine(document, mono,
                    "Statut de livraison réseau : " + metadata.networkStatus());
            addMonoLine(document, mono,
                    "Priorité / Livraison       : Normale");
            addMonoLine(document, mono,
                    "Référence d’entrée message : " + metadata.messageReference());

            addMonoSectionLine(document, "EN-TÊTE DU MESSAGE");
            addMonoLine(document, mono,
                    "Type SWIFT : FIN 103 — Virement client unique");
            addMonoLine(document, monoBold,
                    "Émetteur : PRESTIGE INTERNATIONAL TRUST BANK");
            addMonoLine(document, mono,
                    "           Siège social — service des opérations internationales");
            addMonoLine(document, monoBold, "Récepteur : LCB BANK");
            addMonoLine(document, mono,
                    "           " + safe(operation.banqueBeneficiaire()));

            addMonoSectionLine(document, "TEXTE DU MESSAGE");

            addSwiftField(document, "20:", "Référence de l’émetteur",
                    operation.codeSuivi(), monoBold);

            addSwiftField(document, "23B:", "Code d’opération bancaire",
                    "CRED", monoBold);

            String amount = formatAmountPlain(operation);
            addSwiftField(document, "32A:", "Date valeur / Devise / Montant",
                    "Date            : " + SWIFT_VALUE_DATE.format(operation.dateCreation()) + "\n"
                            + "Devise          : " + operation.devise() + "\n"
                            + "Montant         : " + amount + " (" + operation.devise() + ")\n"
                            + "Taux de change  : 1 " + operation.devise() + " = 1,00 " + operation.devise() + "\n"
                            + "Montant converti: " + amount + " (" + operation.devise() + ")",
                    monoBold);

            addSwiftField(document, "50K:", "Donneur d’ordre et adresse",
                    safeUpper(operation.expediteurNom()) + "\n"
                            + safeLine(operation.expediteurContact()),
                    monoBold);

            addSwiftField(document, "57A:", "Établissement du compte — BIC",
                    safe(operation.banqueBeneficiaire()) + "\n"
                            + safe(operation.ibanBeneficiaire()) + " / "
                            + safe(operation.bicBeneficiaire()) + " / "
                            + safe(operation.numeroCompteBeneficiaire()),
                    monoAccent);

            addSwiftField(document, "59:", "Bénéficiaire et adresse",
                    safeUpper(operation.destinataireNom()) + "\n"
                            + safeLine(operation.destinataireContact()),
                    monoBold);

            addSwiftField(document, "70:", "Informations de remise",
                    safeUpper(operation.description()),
                    monoAccent);

            addSwiftField(document, "71A:", "Détails des frais",
                    "OUR", monoBold);

            addMonoSectionLine(document, "TRAILER DU MESSAGE");
            addMonoLine(document, mono,
                    "CHK : " + metadata.checkToken());
            addMonoLine(document, mono,
                    "PKI : " + metadata.signatureStatus());

            addMonoSectionLine(document, "INTERVENTION");
            addMonoLine(document, mono, "Catégorie     : RAPPORT RÉSEAU (SPÉCIMEN)");
            addMonoLine(document, mono,
                    "Date de création : " + SWIFT_TOP_DATE.format(operation.dateCreation()));
            addMonoLine(document, monoAccent,
                    "Délai estimé   : 2 jours, 15 heures, 22 minutes");
            addMonoLine(document, monoBold,
                    "Application    : INTERFACE SWIFT");
        });
    }

    /* =========================================================
       HEADERS / FOOTERS
       ========================================================= */
    private void addReceiptHeader(Document document, OperationDetailDTO operation)
            throws Exception {
        PdfPTable header = new PdfPTable(new float[]{60, 40});
        header.setWidthPercentage(100);
        header.setSpacingAfter(8);

        PdfPCell left = new PdfPCell();
        left.setBorder(Rectangle.NO_BORDER);
        Paragraph brand = new Paragraph("PITB", brandLogoFont());
        brand.setSpacingAfter(1);
        left.addElement(brand);
        left.addElement(new Paragraph(
                "PRESTIGE INTERNATIONAL TRUST BANK", tinyFont()));
        header.addCell(left);

        PdfPCell right = new PdfPCell();
        right.setBorder(Rectangle.NO_BORDER);
        Paragraph title = new Paragraph(
                "REÇU DE TRANSACTION", receiptTitleFont());
        title.setAlignment(Element.ALIGN_RIGHT);
        right.addElement(title);
        Paragraph spec = new Paragraph(
                "SPÉCIMEN APPLICATIF", tinyGoldFont());
        spec.setAlignment(Element.ALIGN_RIGHT);
        right.addElement(spec);
        header.addCell(right);
        document.add(header);

        Paragraph bankName = new Paragraph(
                "PRESTIGE INTERNATIONAL TRUST BANK.", bankNameFont());
        bankName.setSpacingBefore(2);
        bankName.setSpacingAfter(8);
        document.add(bankName);
    }

    private void addSwiftTopBar(Document document, OperationDetailDTO operation)
            throws Exception {
        PdfPTable top = new PdfPTable(new float[]{40, 40, 20});
        top.setWidthPercentage(100);
        top.setSpacingAfter(4);

        PdfPCell d = new PdfPCell(new Phrase(
                SWIFT_TOP_DATE.format(operation.dateCreation()), tinyMonoFont()));
        d.setBorder(Rectangle.BOTTOM);
        d.setBorderColor(LINE);
        d.setPaddingBottom(4);
        top.addCell(d);

        PdfPCell r = new PdfPCell(new Phrase(
                operation.codeSuivi(), tinyMonoFont()));
        r.setBorder(Rectangle.BOTTOM);
        r.setBorderColor(LINE);
        r.setHorizontalAlignment(Element.ALIGN_CENTER);
        r.setPaddingBottom(4);
        top.addCell(r);

        PdfPCell p = new PdfPCell(new Phrase("1", tinyMonoFont()));
        p.setBorder(Rectangle.BOTTOM);
        p.setBorderColor(LINE);
        p.setHorizontalAlignment(Element.ALIGN_RIGHT);
        p.setPaddingBottom(4);
        top.addCell(p);
        document.add(top);
    }

    private void addReceiptFooter(Document document, OperationDetailDTO operation)
            throws Exception {
        PdfPTable footer = new PdfPTable(new float[]{75, 25});
        footer.setWidthPercentage(100);
        footer.getDefaultCell().setBorder(Rectangle.NO_BORDER);

        PdfPCell noteCell = new PdfPCell();
        noteCell.setBorder(Rectangle.NO_BORDER);
        noteCell.setVerticalAlignment(Element.ALIGN_BOTTOM);

        Paragraph note = new Paragraph(
                "Document généré par l’application de suivi PITB à des fins de démonstration.\n"
                        + "Ce document ne constitue ni une preuve de paiement, ni un transfert de fonds, "
                        + "ni une confirmation bancaire.",
                footerItalicFont());
        note.setLeading(13);
        noteCell.addElement(note);
        footer.addCell(noteCell);

        PdfPCell qrCell = new PdfPCell();
        qrCell.setBorder(Rectangle.NO_BORDER);
        qrCell.setHorizontalAlignment(Element.ALIGN_RIGHT);
        qrCell.setVerticalAlignment(Element.ALIGN_BOTTOM);
        qrCell.addElement(createReferenceQr(operation.codeSuivi()));
        footer.addCell(qrCell);

        document.add(footer);
    }

    /* =========================================================
       BLOCS DE LIGNES
       ========================================================= */
    private void addRule(Document document) throws Exception {
        PdfPTable rule = new PdfPTable(1);
        rule.setWidthPercentage(100);
        PdfPCell cell = new PdfPCell(new Phrase(" "));
        cell.setFixedHeight(1f);
        cell.setBorder(Rectangle.NO_BORDER);
        cell.setBackgroundColor(LINE);
        rule.addCell(cell);
        rule.setSpacingBefore(2);
        rule.setSpacingAfter(10);
        document.add(rule);
    }

    private void addSectionTitle(Document document, String title) throws Exception {
        Paragraph paragraph = new Paragraph(title, sectionFont());
        paragraph.setSpacingBefore(2);
        paragraph.setSpacingAfter(8);
        document.add(paragraph);
    }

    private void addReceiptRow(Document document, String label, String value, boolean bold)
            throws Exception {
        PdfPTable row = new PdfPTable(new float[]{28, 72});
        row.setWidthPercentage(100);
        row.setSpacingAfter(6);

        PdfPCell labelCell = new PdfPCell(new Phrase(label, receiptLabelFont()));
        labelCell.setBorder(Rectangle.NO_BORDER);
        labelCell.setPadding(1);
        row.addCell(labelCell);

        PdfPCell valueCell = new PdfPCell(
                new Phrase(value, bold ? receiptBoldFont() : receiptBodyFont()));
        valueCell.setBorder(Rectangle.NO_BORDER);
        valueCell.setPadding(1);
        row.addCell(valueCell);

        document.add(row);
    }

    private void addStatusRow(Document document, String label, String value)
            throws Exception {
        PdfPTable row = new PdfPTable(new float[]{28, 72});
        row.setWidthPercentage(100);
        row.setSpacingAfter(6);

        PdfPCell labelCell = new PdfPCell(new Phrase(label, receiptLabelFont()));
        labelCell.setBorder(Rectangle.NO_BORDER);
        labelCell.setPadding(1);
        row.addCell(labelCell);

        PdfPCell valueCell = new PdfPCell(new Phrase(value, statusFont()));
        valueCell.setBorder(Rectangle.NO_BORDER);
        valueCell.setPadding(1);
        row.addCell(valueCell);

        document.add(row);
    }

    private void addAmountRow(Document document, String label, String value, boolean highlight)
            throws Exception {
        PdfPTable row = new PdfPTable(new float[]{55, 45});
        row.setWidthPercentage(100);
        row.setSpacingBefore(2);
        row.setSpacingAfter(2);

        PdfPCell labelCell = new PdfPCell(
                new Phrase(label, highlight ? receiptBoldFont() : receiptBodyFont()));
        labelCell.setBorder(Rectangle.NO_BORDER);
        labelCell.setPadding(2);
        row.addCell(labelCell);

        PdfPCell valueCell = new PdfPCell(
                new Phrase(value, highlight ? receiptBoldFont() : receiptBodyFont()));
        valueCell.setBorder(Rectangle.NO_BORDER);
        valueCell.setHorizontalAlignment(Element.ALIGN_LEFT);
        valueCell.setPadding(2);
        row.addCell(valueCell);

        document.add(row);
    }

    private void addMonoSectionLine(Document document, String title) throws Exception {
        Paragraph p = new Paragraph(
                "----------------------------- " + title
                        + " -----------------------------",
                monoBoldFont());
        p.setSpacingBefore(9);
        p.setSpacingAfter(4);
        document.add(p);
    }

    private void addMonoLine(Document document, Font font, String value) throws Exception {
        Paragraph p = new Paragraph(value, font);
        p.setSpacingAfter(2);
        p.setLeading(11);
        document.add(p);
    }

    private void addSwiftField(Document document, String code, String label,
                               String value, Font valueFont) throws Exception {
        Paragraph labelP = new Paragraph(code + "   " + label, monoLabelFont());
        labelP.setSpacingBefore(6);
        labelP.setSpacingAfter(1);
        labelP.setLeading(11);
        document.add(labelP);

        Paragraph valueP = new Paragraph(value, valueFont);
        valueP.setIndentationLeft(30);
        valueP.setLeading(11);
        valueP.setSpacingAfter(4);
        document.add(valueP);
    }

    /* =========================================================
       UTILITAIRES
       ========================================================= */
    private byte[] createPdf(PdfContent content) {
        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4, 40, 40, 34, 36);
            PdfWriter.getInstance(document, output);
            document.open();
            content.write(document);
            document.close();
            return output.toByteArray();
        } catch (Exception exception) {
            throw new IllegalStateException("Impossible de générer le document PDF.", exception);
        }
    }

    private Image createReferenceQr(String reference) throws Exception {
        BitMatrix matrix = new MultiFormatWriter().encode(
                "PITB TRACKING REFERENCE: " + reference,
                BarcodeFormat.QR_CODE, 110, 110,
                Map.of(EncodeHintType.MARGIN, 1));
        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            MatrixToImageWriter.writeToStream(matrix, "PNG", output);
            Image image = Image.getInstance(output.toByteArray());
            image.scaleToFit(78, 78);
            image.setAlignment(Element.ALIGN_RIGHT);
            return image;
        }
    }

    private String receiptStatus(OperationDetailDTO operation) {
        return switch (operation.statut()) {
            case CREEE -> "En attente de revue";
            case EN_COURS -> "En cours de traitement";
            case EN_LIVRAISON -> "En cours de livraison";
            case BLOQUEE -> "Bloquée";
            case TERMINEE -> "Terminée";
        };
    }

    private String formatAmount(OperationDetailDTO operation) {
        return String.format("%,.2f %s", operation.montant(), operation.devise())
                .replace(',', ' ');
    }

    private String formatAmountPlain(OperationDetailDTO operation) {
        return String.format("%,.2f", operation.montant());
    }

    private String safe(String value) {
        return value == null || value.isBlank() ? EMPTY : value.trim();
    }

    private String safeUpper(String value) {
        return value == null || value.isBlank() ? EMPTY : value.trim().toUpperCase();
    }

    private String safeLine(String value) {
        return value == null || value.isBlank() ? EMPTY : value.trim();
    }

    /* =========================================================
       POLICES
       ========================================================= */
    private Font brandLogoFont() {
        return FontFactory.getFont(FontFactory.HELVETICA, 17, Font.BOLD, NAVY);
    }

    private Font bankNameFont() {
        return FontFactory.getFont(FontFactory.HELVETICA, 12, Font.BOLD, NAVY);
    }

    private Font receiptTitleFont() {
        return FontFactory.getFont(FontFactory.HELVETICA, 10, Font.BOLD, INK);
    }

    private Font sectionFont() {
        return FontFactory.getFont(FontFactory.HELVETICA, 9, Font.BOLD, GOLD_INK);
    }

    private Font receiptLabelFont() {
        return FontFactory.getFont(FontFactory.HELVETICA, 8.5f, Font.NORMAL, MUTED);
    }

    private Font receiptBodyFont() {
        return FontFactory.getFont(FontFactory.HELVETICA, 8.5f, Font.NORMAL, INK);
    }

    private Font receiptBoldFont() {
        return FontFactory.getFont(FontFactory.HELVETICA, 8.5f, Font.BOLD, INK);
    }

    private Font statusFont() {
        return FontFactory.getFont(FontFactory.HELVETICA, 8.5f, Font.BOLD, AMBER);
    }

    private Font footerItalicFont() {
        return FontFactory.getFont(FontFactory.HELVETICA, 7.5f, Font.ITALIC, MUTED);
    }

    private Font tinyFont() {
        return FontFactory.getFont(FontFactory.HELVETICA, 6.8f, Font.NORMAL, MUTED);
    }

    private Font tinyGoldFont() {
        return FontFactory.getFont(FontFactory.HELVETICA, 6.8f, Font.BOLD, GOLD_INK);
    }

    private Font tinyMonoFont() {
        return FontFactory.getFont(FontFactory.COURIER, 7.5f, Font.NORMAL, INK);
    }

    private Font monoFont() {
        return FontFactory.getFont(FontFactory.COURIER, 8.5f, Font.NORMAL, INK);
    }

    private Font monoBoldFont() {
        return FontFactory.getFont(FontFactory.COURIER, 8.5f, Font.BOLD, INK);
    }

    private Font monoAccentFont() {
        return FontFactory.getFont(FontFactory.COURIER, 8.5f, Font.BOLD, GOLD_INK);
    }

    private Font monoLabelFont() {
        return FontFactory.getFont(FontFactory.COURIER, 8f, Font.NORMAL, MUTED);
    }

    @FunctionalInterface
    private interface PdfContent {
        void write(Document document) throws Exception;
    }
}