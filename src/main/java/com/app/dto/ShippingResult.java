package com.app.dto;

import lombok.Data;

@Data
public class ShippingResult {
    private Double shippingFee;
    private Double freeShipFrom; // để hiển thị "Miễn phí ship từ xxxđ"
    public ShippingResult(Double shippingFee, Double freeShipFrom) {
        this.shippingFee = shippingFee;
        this.freeShipFrom = freeShipFrom;
    }
}
