package com.app.service;

import java.io.ByteArrayInputStream;

public interface PdfService {
       ByteArrayInputStream generateInvoice(Long orderId);
}
