package com.app.service.impl;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.transaction.annotation.Transactional;
import com.app.dao.*;
import com.app.dto.OrderDTO;
import com.app.dto.OrderDetailDTO;
import com.app.dto.VoucherValidationResult;
import com.app.entity.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.app.service.OrderService;
import com.app.service.VoucherService;
import com.app.service.UserVoucherService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.core.type.TypeReference;

@Service
public class OrderServiceImpl implements OrderService {
    @Autowired
    OrderDAO dao;

    @Autowired
    OrderDetailDAO ddao;

    @Autowired
    AccountDAO adao;

    @Autowired
    ProductDAO pdao;

    @Autowired
    ProductSizeDAO productSizeDAO;

    @Autowired
    VoucherService voucherService;

    @Autowired(required = false)
    UserVoucherService userVoucherService;

    LocalDate endDate = LocalDate.now();
    LocalDate startDate = endDate.minusDays(6);
    Date start = Date.from(startDate.atStartOfDay(ZoneId.systemDefault()).toInstant());
    Date end = Date.from(endDate.atStartOfDay(ZoneId.systemDefault()).toInstant());

    @Transactional
    @Override
    public Order create(JsonNode orderData) {
        ObjectMapper mapper = new ObjectMapper();
        OrderDTO orderDTO = mapper.convertValue(orderData, OrderDTO.class);

        Order order = new Order();
        order.setPhoneNumber(orderDTO.getPhoneNumber());
        order.setAddress(orderDTO.getAddress());
        String paymentMethod = orderDTO.getPaymentMethod();

        if ("COD".equalsIgnoreCase(paymentMethod)) {
            order.setPay(false);
        } else if ("VNPAY".equalsIgnoreCase(paymentMethod)) {
            // Chưa thanh toán, chờ VNPay callback
            order.setPay(false);
        } else {
            order.setPay(false);
        }
        order.setCreateDate(new Date(orderDTO.getOrderDate()));
        order.setStatus("Đã đặt");
        order.setPaymentMethod(orderDTO.getPaymentMethod());

        // Lưu tỉnh, huyện, phí ship, loại đơn
        order.setProvince(orderDTO.getProvince());
        order.setDistrict(orderDTO.getDistrict());
        Double shippingFee = orderDTO.getShippingFee() != null ? orderDTO.getShippingFee() : 0.0;
        order.setShippingFee(shippingFee);
        order.setOrderType("Bán Online");

        // Lấy subtotal và discount từ frontend
        Double subtotal = orderDTO.getSubtotal() != null ? orderDTO.getSubtotal() : orderDTO.getTotalAmount();
        Double discountFromFrontend = orderDTO.getDiscountAmount() != null ? orderDTO.getDiscountAmount() : 0.0;

        // Set tạm subtotal
        order.setSubtotal(subtotal);

        Account account = adao.findByUsername(orderDTO.getUsername());
        order.setAccount(account);

        Double finalDiscount = discountFromFrontend; // Mặc định dùng từ frontend

        // XỬ LÝ VOUCHER
        if (orderDTO.getVoucherCode() != null && !orderDTO.getVoucherCode().trim().isEmpty()) {
            String voucherCode = orderDTO.getVoucherCode().trim();

            VoucherValidationResult validation = voucherService.validateVoucher(
                    voucherCode, subtotal, orderDTO.getUsername());

            if (validation.isValid()) {
                finalDiscount = voucherService.calculateDiscount(voucherCode, subtotal);

                Voucher appliedVoucher = null;
                Optional<Voucher> voucherOpt = voucherService.findByCode(voucherCode);
                if (voucherOpt.isPresent()) {
                    appliedVoucher = voucherOpt.get();
                    order.setVoucher(appliedVoucher);
                    order.setDiscountAmount(finalDiscount);

                    // Dùng biến tạm → không lỗi lambda!
                    voucherService.incrementUsageCount(appliedVoucher.getId());

                    if (orderDTO.getUsername() != null && userVoucherService != null) {
                        userVoucherService.createOrMarkAsUsed(orderDTO.getUsername(), appliedVoucher.getId());
                    }
                }
            } else {
                finalDiscount = 0.0;
                order.setVoucher(null);
                order.setDiscountAmount(0.0);
                System.out.println("WARNING: Voucher không hợp lệ: " + validation.getMessage());
            }
        }

        // TÍNH TỔNG CUỐI CÙNG – CHỈ 1 LẦN DUY NHẤT Ở ĐÂY!
        Double finalTotal = subtotal - finalDiscount + shippingFee;
        order.setTotalAmount(finalTotal.floatValue());

        // Lưu order trước khi lưu chi tiết
        dao.save(order);

        // Lưu chi tiết đơn hàng
        TypeReference<List<OrderDetailDTO>> type = new TypeReference<>() {
        };
        List<OrderDetailDTO> detailDTOs = mapper.convertValue(orderData.get("orderDetails"), type);

        List<OrderDetail> details = detailDTOs.stream().map(dto -> {
            Product product = pdao.findById(dto.getProductId())
                    .orElseThrow(() -> new RuntimeException("Product not found"));

            // ĐÚNG: Lấy đúng ProductSize theo sizeId mà khách chọn
            ProductSize productSize = productSizeDAO.findById(Math.toIntExact(dto.getSizeId()))
                    .orElseThrow(() -> new RuntimeException("Không tìm thấy biến thể ID: " + dto.getSizeId()));

            if (productSize.getProduct() == null
                    || !productSize.getProduct().getId().equals(dto.getProductId())) {
                throw new IllegalArgumentException("Biến thể không thuộc sản phẩm đã chọn!");
            }

            if (productSize.getColor() == null || productSize.getColor().getId() == null) {
                throw new IllegalArgumentException("Biến thể sản phẩm chưa có màu sắc, không thể tạo đơn hàng!");
            }

            OrderDetail detail = new OrderDetail();
            detail.setOrder(order);
            detail.setProduct(product);
            detail.setQuantity(dto.getQuantity());
            detail.setReviewstatus(dto.getReviewstatus() != null ? dto.getReviewstatus() : false);

            // Lấy size từ ProductSize đúng với sizeId khách chọn. Gộp cả Màu và Size
            String colorName = productSize.getColor().getName();
            String finalSizeLabel = colorName + " - " + productSize.getSize();
            detail.setSize(finalSizeLabel);

            // Giá sản phẩm: Giá biến thể được ưu tiên
            Double itemPrice = productSize.getPrice() != null ? productSize.getPrice() : product.getPrice();
            detail.setUnitPrice(itemPrice);

            return detail;
        }).collect(Collectors.toList());

        ddao.saveAll(details);
        return order;
    }

    @Override
    public Order findById(Long id) {
        return dao.findById(id).get();
    }

    @Override
    public List<Order> findByUsername(String username, String status) {
        return dao.findByUsername(username, status);
    }

    @Override
    public Object getTotalAmountCurrentDay() {
        return dao.totalAmountCurrentDay();
    }

    @Override
    public Integer totalProductSold() {
        return ddao.totalProductSoldCurrentDay(new Date());
    }

    @Override
    public List<Object[]> top5ProductAWeek() {
        return ddao.getTop5SellingProductsForWeek(start, end);
    }

    @Override
    public List<Order> findAll() {
        return dao.findAll();
    }

    @Override
    public List<OrderDetail> getOrderDetail(Long orderId) {
        return ddao.findByOrderId(orderId);
    }

    @Override
    public List<Object[]> getRevenueForAWeek(Date start, Date end) {
        return dao.getRevenueByDateRange(start, end);
    }

    @Override
    @Transactional
    public void updatePaymentStatus(Long orderId, boolean paid) {

        Optional<Order> optional = dao.findById(orderId);

        if (optional.isPresent()) {

            Order order = optional.get();

            // Nếu đơn đã thanh toán thành công rồi thì không cho ghi đè nữa
            // (tránh trường hợp callback VNPay bị gọi lặp lại)
            if (Boolean.TRUE.equals(order.getPay())) {
                System.out.println("Đơn hàng " + orderId + " đã được xử lý trước đó, bỏ qua callback lặp.");
                return;
            }

            if (paid) {

                order.setPay(true);
                order.setStatus("Đã đặt");

                dao.save(order);

                // trừ kho sau khi thanh toán thành công
                subtractStock(order);

            } else {

                order.setPay(false);
                order.setStatus("Thanh toán thất bại");

                dao.save(order);
            }
        }
    }
    @Transactional
    @Override
    public void subtractStock(Order order) {

        List<OrderDetail> details = ddao.findByOrder(order);

        for (OrderDetail detail : details) {

            Long productId = Long.valueOf(detail.getProduct().getId());
            String size = detail.getSize();
            int orderQty = detail.getQuantity();

            List<ProductSize> sizes = productSizeDAO.findByProductId(productId);

            ProductSize ps = sizes.stream()
                    .filter(s -> {
                        String colorName = s.getColor() != null ? s.getColor().getName() : null;

                        String composite =
                                (colorName != null && !colorName.isEmpty())
                                        ? colorName + " - " + s.getSize()
                                        : s.getSize();

                        return composite.equals(size) || s.getSize().equals(size);
                    })
                    .findFirst()
                    .orElseThrow(() ->
                            new RuntimeException("Không tìm thấy ProductSize"));

            int remain = ps.getQuantity() - orderQty;

            ps.setQuantity(Math.max(remain, 0));

            productSizeDAO.save(ps);
        }
    }
}
