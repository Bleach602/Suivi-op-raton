package com.suivi.operations.controller;

import com.suivi.operations.dto.OperationDetailDTO;
import com.suivi.operations.service.OperationService;
import com.suivi.operations.service.PdfService;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/tracking/result/documents")
public class DocumentController {

    private final OperationService operationService;
    private final PdfService pdfService;

    public DocumentController(OperationService operationService, PdfService pdfService) {
        this.operationService = operationService;
        this.pdfService = pdfService;
    }

    @GetMapping("/{code}/receipt")
    public ResponseEntity<byte[]> downloadReceipt(@PathVariable String code) {
        OperationDetailDTO operation = operationService.rechercherParReference(code);
        if (operation == null) {
            return ResponseEntity.notFound().build();
        }
        try {
            byte[] pdf = pdfService.generateReceiptSpecimen(operation);
            return pdfResponse(pdf, "PITB-RECEIPT-" + operation.codeSuivi() + ".pdf");
        } catch (RuntimeException ex) {
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/{code}/swift")
    public ResponseEntity<byte[]> downloadSwiftSpecimen(@PathVariable String code) {
        OperationDetailDTO operation = operationService.rechercherParReference(code);
        if (operation == null) {
            return ResponseEntity.notFound().build();
        }
        try {
            byte[] pdf = pdfService.generateSwiftSpecimen(operation);
            return pdfResponse(pdf, "PITB-SWIFT-MT103-" + operation.codeSuivi() + ".pdf");
        } catch (RuntimeException ex) {
            return ResponseEntity.internalServerError().build();
        }
    }

    private ResponseEntity<byte[]> pdfResponse(byte[] content, String filename) {
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .contentLength(content.length)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + filename + "\"")
                .header("X-Content-Type-Options", "nosniff")
                .cacheControl(CacheControl.noStore())
                .body(content);
    }
}