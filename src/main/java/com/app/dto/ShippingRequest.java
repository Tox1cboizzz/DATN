package com.app.dto;

import lombok.Data;

@Data
public class ShippingRequest {
    private String province;
    private String district;
    private Double subtotal;
}
