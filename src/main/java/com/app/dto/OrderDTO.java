package com.app.dto;

import lombok.Data;

import java.util.List;

@Data
public class OrderDTO {
    private String phoneNumber;
    private String address;
    private String paymentMethod;
    private Float totalAmount;
    private Long orderDate;
    private String username; // nếu cần
    private String voucherCode; // Mã voucher
    private Double discountAmount; // Số tiền giảm giá
    private Double subtotal; // Tổng tiền trước khi giảm
    private List<OrderDetailDTO> orderDetails;
    private Double shippingFee;
    private String province;
    private String district;
}
