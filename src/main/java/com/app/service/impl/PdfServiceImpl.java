package com.app.service.impl;

import com.app.dao.OrderDAO;
import com.app.entity.Order;
import com.app.entity.OrderDetail;
import com.app.service.PdfService;
import com.app.service.PdfService;
import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.text.DecimalFormat;
import java.util.stream.Stream;
import java.awt.Color;


@Service
public class PdfServiceImpl implements PdfService {

     @Autowired
    OrderDAO orderDAO;

    private static final DecimalFormat df = new DecimalFormat("#,###");

    @Override
    public ByteArrayInputStream generateInvoice(Long orderId) {
        try {
            Order order = orderDAO.findById(orderId).orElseThrow();

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            Document doc = new Document(PageSize.A5, 20, 20, 20, 20);

            PdfWriter.getInstance(doc, out);
            doc.open();

            // ===========================
            // 🔷 TIÊU ĐỀ HÓA ĐƠN
            // ===========================
            Paragraph title = new Paragraph(
                    "CỬA HÀNG BÁN GIÀY SUPREME",
                    new Font(Font.HELVETICA, 18, Font.BOLD)
            );
            title.setAlignment(Element.ALIGN_CENTER);
            doc.add(title);

            doc.add(new Paragraph("\nHÓA ĐƠN BÁN HÀNG\n",
                    new Font(Font.HELVETICA, 16, Font.BOLD)));

            // ===========================
            // 🔷 THÔNG TIN ĐƠN HÀNG
            // ===========================
            String fullname = order.getAccount() != null ? order.getAccount().getFullname() : "Khách lẻ";
            String phone = order.getAccount() != null ? order.getAccount().getSdt() : "Không có";
            String address = order.getAccount() != null ? order.getAccount().getAddress() : "Không có";

            doc.add(new Paragraph("Mã đơn: " + order.getId()));
            doc.add(new Paragraph("Ngày tạo: " + order.getCreateDate()));
            doc.add(new Paragraph("Khách hàng: " + fullname));
            doc.add(new Paragraph("SĐT: " + phone));
            doc.add(new Paragraph("Địa chỉ: " + address));
            doc.add(new Paragraph("Thanh toán: " + order.getPaymentMethod()));

            doc.add(Chunk.NEWLINE);

            // ===========================
            // 🔷 BẢNG SẢN PHẨM
            // ===========================
            PdfPTable table = new PdfPTable(5);
            table.setWidthPercentage(100);
            table.setWidths(new float[]{3f, 1.2f, 1.5f, 1f, 1.8f});

            addTableHeader(table);

            double totalAmount = 0;
            List<OrderDetail> details = order.getOrderDetails();

            for (OrderDetail od : details) {
                double price = od.getProduct().getPrice();
                double lineTotal = price * od.getQuantity();
                totalAmount += lineTotal;

                table.addCell(cell(od.getProduct().getName()));
                table.addCell(cell(od.getSize()));
                table.addCell(center(df.format(price)));
                table.addCell(center(String.valueOf(od.getQuantity())));
                table.addCell(center(df.format(lineTotal)));
            }

            doc.add(table);

            // ===========================
            // 🔷 TỔNG CỘNG
            // ===========================
            doc.add(Chunk.NEWLINE);

            Paragraph totalP = new Paragraph(
                    "TỔNG CỘNG: " + df.format(totalAmount) + " VNĐ",
                    new Font(Font.HELVETICA, 14, Font.BOLD)
            );
            totalP.setAlignment(Element.ALIGN_RIGHT);
            doc.add(totalP);

            doc.add(new Paragraph("\nCảm ơn quý khách đã mua hàng!"));

            doc.close();
            return new ByteArrayInputStream(out.toByteArray());

        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }


    // ===========================
    // 🔷 HÀM TẠO HEADER
    // ===========================
    private void addTableHeader(PdfPTable table) {
        Stream.of("Sản phẩm", "Size", "Giá", "SL", "T.Tiền").forEach(title -> {
            PdfPCell header = new PdfPCell(new Phrase(
                    title,
                    new Font(Font.HELVETICA, 12, Font.BOLD)
            ));
            header.setHorizontalAlignment(Element.ALIGN_CENTER);
            header.setBackgroundColor(new Color(220, 220, 220));
            header.setPadding(4);
            table.addCell(header);
        });
    }

    // ===========================
    // 🔷 CELL STYLE
    // ===========================
    private PdfPCell cell(String text) {
        PdfPCell c = new PdfPCell(new Phrase(text));
        c.setPadding(5);
        return c;
    }

    private PdfPCell center(String text) {
        PdfPCell c = new PdfPCell(new Phrase(text));
        c.setHorizontalAlignment(Element.ALIGN_CENTER);
        c.setPadding(5);
        return c;
    }
}
