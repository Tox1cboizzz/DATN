package com.app.rest.controller;

import com.app.service.PdfService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.io.ByteArrayInputStream;
import java.io.IOException;

@RestController
@RequestMapping("/rest/invoice") // ⚠️ Quan trọng: FE phải gọi /rest/invoice/...
public class InvoiceRestController {

    @Autowired
    private PdfService pdfService;

    @GetMapping("/print/{orderId}")
    public ResponseEntity<byte[]> printInvoice(@PathVariable("orderId") Long orderId) {

        try {
            ByteArrayInputStream bis = pdfService.generateInvoice(orderId);

            if (bis == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(null);
            }

            byte[] pdfBytes = bis.readAllBytes();

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);

            // File tải về có tên invoice_123.pdf
            headers.setContentDispositionFormData(
                    "attachment",
                    "invoice_" + orderId + ".pdf"
            );

            return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(null);
        }
    }
}
