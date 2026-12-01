package com.app.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ReviewableProductDTO {
    private Long orderDetailId;
    private Integer productId;
    private String productName;
    private String productImage;
}