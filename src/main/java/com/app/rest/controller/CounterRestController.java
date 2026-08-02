package com.app.rest.controller;

import java.util.Date;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.app.dao.AccountDAO;
import com.app.dao.OrderDAO;
import com.app.dao.OrderDetailDAO;
import com.app.dao.ProductSizeDAO;
import com.app.dao.VoucherDAO;
import com.app.entity.Account;
import com.app.entity.Order;
import com.app.entity.OrderDetail;
import com.app.entity.Voucher;
import com.app.entity.ProductSize;
import com.app.service.VoucherService;
import com.app.service.UserVoucherService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@CrossOrigin("*")
@RestController
@RequestMapping("/rest/counters")
public class CounterRestController {
    @Autowired
    AccountDAO accountDAO;

    @Autowired
    OrderDAO orderDAO;

    @Autowired
    OrderDetailDAO orderDetailDAO;

    @Autowired
    ObjectMapper objectMapper;

    @Autowired
    ProductSizeDAO productSizeDAO;

    @Autowired
    VoucherDAO voucherDAO;

    @Autowired
    VoucherService voucherService;

    @Autowired
    UserVoucherService userVoucherService;

    /**
     * Tạo đơn hàng mới từ JsonNode (gửi từ AngularJS)
     */
    @PostMapping
    public Order create(@RequestBody JsonNode orderData) {
        try {
            // 1. Convert order cơ bản
            Order order = objectMapper.convertValue(orderData.get("order"), Order.class);

            order.setCreateDate(new Date());
            order.setStatus(order.getStatus() == null ? "Hoàn thành" : order.getStatus());
            order.setOrderType("Tại quầy");

            // đảm bảo không null
            if (order.getPaymentMethod() == null)
                order.setPaymentMethod("CASH");

            // 2. Lấy username từ JSON nếu có
            Account acc = null;
            if (orderData.get("order").has("account") && orderData.get("order").get("account").has("username")) {
                String username = orderData.get("order").get("account").get("username").asText();
                if (username != null && !username.trim().isEmpty()) {
                    acc = accountDAO.findById(username).orElse(null);
                }
            }

            // 4. GÁN ACCOUNT CHO ORDER (có thể null nếu là khách lẻ)
            order.setAccount(acc);

            // 5. Default payment nếu thiếu
            if (order.getPaymentMethod() == null)
                order.setPaymentMethod("CASH");

            // nhận pay từ FE
            Boolean pay = order.getPay();
            if (pay == null)
                pay = true; // ← mặc định đã thanh toán
            order.setPay(pay);

            // 6. Tính tổng tiền
            double subtotal = 0;
            JsonNode detailsNode = orderData.get("orderDetails");
            for (JsonNode d : detailsNode) {
                double price = d.get("price").asDouble();
                int quantity = d.get("quantity").asInt();

                double itemDiscountRate = d.has("discountRate") ? d.get("discountRate").asDouble() : 0.0;
                subtotal += (price * (1 - itemDiscountRate)) * quantity;
            }

            // Lưu subtotal (tổng ban đầu trước khi giảm giá)
            order.setSubtotal(subtotal);

            // 7. Xử lý voucher nếu có
            String voucherCode = null;
            if (orderData.get("order").has("voucherCode") && !orderData.get("order").get("voucherCode").isNull()) {
                voucherCode = orderData.get("order").get("voucherCode").asText();

                if (voucherCode != null && !voucherCode.trim().isEmpty()) {
                    // Tìm voucher trong DB
                    Optional<Voucher> voucherOpt = voucherService.findByCode(voucherCode);

                    if (voucherOpt.isPresent()) {
                        Voucher voucher = voucherOpt.get();

                        // Validate voucher
                        String checkUsername = acc != null ? acc.getUsername() : null;
                        if (voucherService.validateVoucher(voucherCode, subtotal, checkUsername).isValid()) {
                            // Gán voucher cho order
                            order.setVoucher(voucher);

                            // Lấy discountAmount từ frontend nếu có
                            if (orderData.get("order").has("discountAmount")
                                    && !orderData.get("order").get("discountAmount").isNull()) {
                                Double discountAmount = orderData.get("order").get("discountAmount").asDouble();
                                order.setDiscountAmount(discountAmount);

                                // Cập nhật tổng tiền sau khi giảm giá
                                double finalAmount = subtotal - discountAmount;
                                order.setTotalAmount((float) finalAmount);
                            } else {
                                // Tính discountAmount nếu không có từ frontend
                                Double discountAmount = voucherService.calculateDiscount(voucherCode, subtotal);
                                order.setDiscountAmount(discountAmount);

                                // Cập nhật tổng tiền sau khi giảm giá
                                double finalAmount = subtotal - discountAmount;
                                order.setTotalAmount((float) finalAmount);
                            }

                            // Đánh dấu voucher đã được sử dụng
                            try {
                                voucherService.incrementUsageCount(voucher.getId());
                                if (acc != null) {
                                    userVoucherService.createOrMarkAsUsed(acc.getUsername(), voucher.getId());
                                }
                            } catch (Exception e) {
                                System.out.println("WARNING: Không thể đánh dấu voucher đã dùng: " + e.getMessage());
                            }
                        } else {
                            // Nếu voucher không hợp lệ, vẫn lưu tổng tiền ban đầu
                            order.setTotalAmount((float) subtotal);
                        }
                    } else {
                        // Nếu không tìm thấy voucher, vẫn lưu tổng tiền ban đầu
                        order.setTotalAmount((float) subtotal);
                    }
                } else {
                    // Nếu voucherCode rỗng, vẫn lưu tổng tiền ban đầu
                    order.setTotalAmount((float) subtotal);
                }
            } else {
                // Nếu không có voucher, vẫn lưu tổng tiền ban đầu
                order.setTotalAmount((float) subtotal);
            }

            // 8. LƯU ORDER
            Order savedOrder = orderDAO.save(order);

            // 9. LƯU CHI TIẾT
            for (JsonNode d : detailsNode) {
                OrderDetail detail = objectMapper.convertValue(d, OrderDetail.class);
                detail.setOrder(savedOrder);
                orderDetailDAO.save(detail);

                // Cập nhật tồn kho theo Biến Thể
                Integer variantId = d.has("variantId") && !d.get("variantId").isNull() ? d.get("variantId").asInt()
                        : null;
                if (variantId != null) {
                    ProductSize ps = productSizeDAO.findById(variantId).orElse(null);
                    if (ps != null) {
                        ps.setQuantity(ps.getQuantity() - detail.getQuantity());
                        productSizeDAO.save(ps);
                    }
                } else {
                    productSizeDAO.updateQuantityAfterOrder(
                            detail.getProduct().getId(),
                            detail.getSize(),
                            detail.getQuantity());
                }
            }

            return savedOrder;

        } catch (Exception e) {
            e.printStackTrace();
            throw new RuntimeException("Lỗi tạo đơn hàng tại quầy!");
        }
    }

    /**
     * Lấy toàn bộ đơn hàng
     */
    @GetMapping
    public List<Order> getAll() {
        return orderDAO.findAll();
    }

    /**
     * Lấy đơn hàng theo ID
     */
    @GetMapping("/{id}")
    public Order getOne(@PathVariable("id") Long id) {
        return orderDAO.findById(id).orElse(null);
    }

    /**
     * Cập nhật trạng thái đơn hàng
     */
    @PutMapping("/{id}/status")
    public Order updateStatus(@PathVariable("id") Long id, @RequestParam("status") String status) {
        Order order = orderDAO.findById(id).orElse(null);
        if (order != null) {
            order.setStatus(status);
            return orderDAO.save(order);
        }
        throw new RuntimeException("Không tìm thấy đơn hàng!");
    }

    /**
     * Lọc đơn hàng theo ngày
     */
    @GetMapping("/by-date")
    public List<Order> getByDate(
            @RequestParam("from") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) Date from,
            @RequestParam("to") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) Date to) {
        return orderDAO.findByCreateDateBetween(from, to);
    }

    @Autowired
    com.app.service.VnPayService vnPayService;
    @Autowired
    jakarta.servlet.http.HttpServletRequest request;

    @GetMapping("/{id}/vnpay-url")
    public ResponseEntity<?> getVnPayUrl(@PathVariable("id") Long id) {
        Order order = orderDAO.findById(id).orElse(null);
        if (order == null)
            return ResponseEntity.notFound().build();
        String vnpayUrl = vnPayService.createPaymentUrl(
                (long) order.getId(),
                order.getTotalAmount() != null ? order.getTotalAmount().longValue() : 0,
                "Thanh toan don hang #" + order.getId(),
                request);
        return ResponseEntity.ok(java.util.Collections.singletonMap("url", vnpayUrl));
    }
}
