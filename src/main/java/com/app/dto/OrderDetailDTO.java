package com.app.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class OrderDetailDTO {
    private int quantity;
    private Boolean reviewstatus;
    private String size;
    private Long sizeId;
    private int orderId;
    private int productId;
    private Double unitPrice;
}
