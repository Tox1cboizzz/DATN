package com.app.dto;

import com.app.entity.Product;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class BestSellerDTO {
    private Product product;
    private Long soldCount;
    private Long reviewCount;
}