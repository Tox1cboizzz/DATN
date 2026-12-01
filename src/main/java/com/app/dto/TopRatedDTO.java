package com.app.dto;

import com.app.entity.Product;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class TopRatedDTO {
    private Product product;
    private Double avgStar;
    private Long reviewCount;
}
