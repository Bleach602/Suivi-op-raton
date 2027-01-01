package com.suivi.operations.controller;

import com.suivi.operations.service.PdfService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/tracking/result/documents")
public class DocumentController {

    private final PdfService pdfService;

    public DocumentController(PdfService pdfService) {
        this.pdfService = pdfService;
    }

    @GetMapping("/receipt")
    public ResponseEntity<byte[]> downloadReceipt() {
        return pdfResponse(
                pdfService.generateReceiptSpecimen(),
                "PITB-DEMO-RECEIPT-TRN-20261231170548-870874.pdf"
        );
    }

    @GetMapping("/swift")
    public ResponseEntity<byte[]> downloadSwiftSpecimen() {
        return pdfResponse(
                pdfService.generateSwiftSpecimen(),
                "PITB-DEMO-SWIFT-SPECIMEN-TRN-20261231170548-870874.pdf"
        );
    }

    private ResponseEntity<byte[]> pdfResponse(byte[] content, String filename) {
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(content);
    }
}
